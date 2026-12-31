package com.orbit.documents;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Zero-AI deterministic roadmap extractor.
 * Detects phases, subjects/modules, topics, subtopics, learning tasks, durations,
 * practice/revision flags, deadlines, and duplicate warnings.
 * Never marks any imported topic as completed.
 */
public final class HeuristicRoadmapParser {

    private static final Pattern HOURS_PATTERN = Pattern.compile("(?i)(?:\\(|\\[|\\b)(\\d+(?:\\.\\d+)?)\\s*(?:h|hr|hrs|hour|hours)\\b");
    private static final Pattern MINS_PATTERN = Pattern.compile("(?i)(?:\\(|\\[|\\b)(\\d+)\\s*(?:m|min|mins|minute|minutes)\\b");
    private static final Pattern DEADLINE_PATTERN = Pattern.compile("(?i)(?:due|deadline)[:\\s]+(\\d{4}-\\d{2}-\\d{2})");
    private static final Pattern BULLET_PATTERN = Pattern.compile("^(\\s*)(?:[-*+]|\\d+[.)])\\s+(.*)$");

    private HeuristicRoadmapParser() {}

    public record ParseOutput(DocumentDtos.ParsedRoadmapPreview preview, List<String> warnings) {}

    public static ParseOutput parseText(String roadmapName, String category, String rawText) {
        List<String> warnings = new ArrayList<>();
        if (rawText == null || rawText.isBlank()) {
            warnings.add("Document contained no readable text.");
            return new ParseOutput(
                    new DocumentDtos.ParsedRoadmapPreview(cleanName(roadmapName), null, category, null, List.of()),
                    warnings
            );
        }

        // Mutable builders while scanning lines
        List<MutablePhase> phases = new ArrayList<>();
        MutablePhase currentPhase = null;
        MutableSubject currentSubject = null;
        MutableTopic currentTopic = null;
        Set<String> seenTopics = new HashSet<>();
        Set<String> duplicateTopics = new HashSet<>();
        int missingDurationCount = 0;

        String[] lines = rawText.split("\\R");
        for (String rawLine : lines) {
            if (rawLine.isBlank()) continue;
            String trimmed = rawLine.trim();

            if (trimmed.startsWith("### ")) {
                String clean = stripMetadata(trimmed.substring(4));
                if (currentPhase == null) currentPhase = ensurePhase(phases, "Phase 1");
                if (currentSubject == null) currentSubject = ensureSubject(currentPhase, "General");
                currentTopic = createTopic(clean, trimmed, seenTopics, duplicateTopics);
                if (!hasExplicitDuration(trimmed)) missingDurationCount++;
                currentSubject.topics.add(currentTopic);
            } else if (trimmed.startsWith("## ")) {
                String clean = stripMetadata(trimmed.substring(3));
                if (currentPhase == null) currentPhase = ensurePhase(phases, "Phase 1");
                currentSubject = new MutableSubject(clean);
                currentPhase.subjects.add(currentSubject);
                currentTopic = null;
            } else if (trimmed.startsWith("# ")) {
                String clean = stripMetadata(trimmed.substring(2));
                currentPhase = new MutablePhase(clean);
                phases.add(currentPhase);
                currentSubject = null;
                currentTopic = null;
            } else if (trimmed.toLowerCase(Locale.ROOT).startsWith("phase ")) {
                currentPhase = new MutablePhase(stripMetadata(trimmed));
                phases.add(currentPhase);
                currentSubject = null;
                currentTopic = null;
            } else if (trimmed.toLowerCase(Locale.ROOT).startsWith("module ") || trimmed.toLowerCase(Locale.ROOT).startsWith("subject ")) {
                if (currentPhase == null) currentPhase = ensurePhase(phases, "Phase 1");
                currentSubject = new MutableSubject(stripMetadata(trimmed));
                currentPhase.subjects.add(currentSubject);
                currentTopic = null;
            } else {
                Matcher bullet = BULLET_PATTERN.matcher(rawLine);
                if (bullet.matches()) {
                    int indent = bullet.group(1).length();
                    String itemText = bullet.group(2).trim();
                    String clean = stripMetadata(itemText);
                    if (currentPhase == null) currentPhase = ensurePhase(phases, "Phase 1");
                    if (currentSubject == null) currentSubject = ensureSubject(currentPhase, "General");

                    if (indent >= 4 && currentTopic != null) {
                        currentTopic.tasks.add(new DocumentDtos.ParsedTask(
                                clean,
                                detectTaskType(itemText),
                                extractMinutes(itemText, 30)
                        ));
                    } else if (indent >= 2 && currentTopic != null) {
                        currentTopic.subtopics.add(new DocumentDtos.ParsedSubtopic(
                                clean,
                                extractMinutes(itemText, 30),
                                List.of()
                        ));
                    } else {
                        currentTopic = createTopic(clean, itemText, seenTopics, duplicateTopics);
                        if (!hasExplicitDuration(itemText)) missingDurationCount++;
                        currentSubject.topics.add(currentTopic);
                    }
                } else {
                    if (currentPhase == null) currentPhase = ensurePhase(phases, "Phase 1");
                    if (currentSubject == null) currentSubject = ensureSubject(currentPhase, "General");
                    currentTopic = createTopic(stripMetadata(trimmed), trimmed, seenTopics, duplicateTopics);
                    if (!hasExplicitDuration(trimmed)) missingDurationCount++;
                    currentSubject.topics.add(currentTopic);
                }
            }
        }

        if (phases.isEmpty()) {
            warnings.add("No structured phases or topics were detected.");
        }
        if (!duplicateTopics.isEmpty()) {
            warnings.add("Duplicate topic names detected: " + String.join(", ", duplicateTopics));
        }
        if (missingDurationCount > 0) {
            warnings.add(missingDurationCount + " topic(s) defaulted to 60 minutes. Review estimates before saving.");
        }

        DocumentDtos.ParsedRoadmapPreview preview = new DocumentDtos.ParsedRoadmapPreview(
                cleanName(roadmapName),
                null,
                category,
                null,
                phases.stream().map(MutablePhase::toDto).toList()
        );
        return new ParseOutput(preview, warnings);
    }

    public static ParseOutput parseTabular(String roadmapName, String category, List<List<String>> rows) {
        List<String> warnings = new ArrayList<>();
        if (rows == null || rows.isEmpty()) {
            warnings.add("Spreadsheet/CSV contained no rows.");
            return new ParseOutput(
                    new DocumentDtos.ParsedRoadmapPreview(cleanName(roadmapName), null, category, null, List.of()),
                    warnings
            );
        }

        int startIdx = 0;
        Map<String, Integer> colMap = detectColumns(rows.get(0));
        if (!colMap.isEmpty()) {
            startIdx = 1;
        } else {
            warnings.add("Header row not recognized; assuming columns: Phase, Subject, Topic, Minutes.");
            colMap.put("phase", 0);
            colMap.put("subject", 1);
            colMap.put("topic", 2);
            colMap.put("minutes", 3);
        }

        Map<String, MutablePhase> phaseMap = new LinkedHashMap<>();
        Set<String> seenTopics = new HashSet<>();
        Set<String> duplicateTopics = new HashSet<>();

        for (int i = startIdx; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            String phaseName = valueAt(row, colMap.get("phase"), "Phase 1");
            String subjectName = valueAt(row, colMap.get("subject"), "General");
            String topicName = valueAt(row, colMap.get("topic"), "");
            if (topicName.isBlank()) continue;

            int minutes = parseMinutesCell(valueAt(row, colMap.get("minutes"), ""),
                    valueAt(row, colMap.get("hours"), ""));
            boolean practice = parseBoolCell(valueAt(row, colMap.get("practice"), ""));
            boolean revision = !colMap.containsKey("revision") || parseBoolCell(valueAt(row, colMap.get("revision"), "true"));
            LocalDate deadline = parseDateCell(valueAt(row, colMap.get("deadline"), ""));

            String normTopic = topicName.toLowerCase(Locale.ROOT);
            if (!seenTopics.add(normTopic)) {
                duplicateTopics.add(topicName);
            }

            MutablePhase phase = phaseMap.computeIfAbsent(phaseName, MutablePhase::new);
            MutableSubject subject = phase.subjects.stream()
                    .filter(s -> s.name.equalsIgnoreCase(subjectName))
                    .findFirst()
                    .orElseGet(() -> {
                        MutableSubject s = new MutableSubject(subjectName);
                        phase.subjects.add(s);
                        return s;
                    });
            MutableTopic topic = new MutableTopic(topicName, minutes, practice, revision, deadline);
            String subName = valueAt(row, colMap.get("subtopic"), "");
            if (!subName.isBlank()) {
                topic.subtopics.add(new DocumentDtos.ParsedSubtopic(subName, Math.min(minutes, 30), List.of()));
            }
            subject.topics.add(topic);
        }

        if (!duplicateTopics.isEmpty()) {
            warnings.add("Duplicate topic names detected: " + String.join(", ", duplicateTopics));
        }

        return new ParseOutput(
                new DocumentDtos.ParsedRoadmapPreview(
                        cleanName(roadmapName),
                        null,
                        category,
                        null,
                        phaseMap.values().stream().map(MutablePhase::toDto).toList()
                ),
                warnings
        );
    }

    private static Map<String, Integer> detectColumns(List<String> header) {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (int i = 0; i < header.size(); i++) {
            String h = header.get(i).toLowerCase(Locale.ROOT).trim();
            if (h.contains("phase")) map.putIfAbsent("phase", i);
            else if (h.contains("subject") || h.contains("module")) map.putIfAbsent("subject", i);
            else if (h.contains("subtopic")) map.putIfAbsent("subtopic", i);
            else if (h.contains("topic") || h.contains("title") || h.contains("name")) map.putIfAbsent("topic", i);
            else if (h.contains("minute") || h.contains("min")) map.putIfAbsent("minutes", i);
            else if (h.contains("hour") || h.contains("duration") || h.contains("est")) map.putIfAbsent("hours", i);
            else if (h.contains("practice")) map.putIfAbsent("practice", i);
            else if (h.contains("revision") || h.contains("revise")) map.putIfAbsent("revision", i);
            else if (h.contains("deadline") || h.contains("due")) map.putIfAbsent("deadline", i);
        }
        return map.containsKey("topic") ? map : Map.of();
    }

    private static MutableTopic createTopic(String clean, String raw, Set<String> seen, Set<String> dupes) {
        if (!seen.add(clean.toLowerCase(Locale.ROOT))) {
            dupes.add(clean);
        }
        String lower = raw.toLowerCase(Locale.ROOT);
        boolean practice = lower.contains("practice") || lower.contains("pyq") || lower.contains("mcq") || lower.contains("exercise");
        boolean revision = !lower.contains("no-revision");
        return new MutableTopic(clean, extractMinutes(raw, 60), practice, revision, extractDeadline(raw));
    }

    private static boolean hasExplicitDuration(String line) {
        return HOURS_PATTERN.matcher(line).find() || MINS_PATTERN.matcher(line).find();
    }

    private static int extractMinutes(String line, int fallback) {
        Matcher hm = HOURS_PATTERN.matcher(line);
        if (hm.find()) {
            return Math.max(5, (int) Math.round(Double.parseDouble(hm.group(1)) * 60.0));
        }
        Matcher mm = MINS_PATTERN.matcher(line);
        if (mm.find()) {
            return Math.max(5, Integer.parseInt(mm.group(1)));
        }
        return fallback;
    }

    private static LocalDate extractDeadline(String line) {
        Matcher m = DEADLINE_PATTERN.matcher(line);
        if (m.find()) {
            return parseDateCell(m.group(1));
        }
        return null;
    }

    private static String stripMetadata(String text) {
        String s = text
                .replaceAll("(?i)\\(\\s*\\d+(?:\\.\\d+)?\\s*(?:h|hr|hrs|hour|hours|m|min|mins|minute|minutes)\\s*\\)", "")
                .replaceAll("(?i)\\[\\s*(?:practice|revision|pyq|mcq|\\d+(?:\\.\\d+)?[hm])\\s*]", "")
                .replaceAll("(?i)(?:due|deadline)[:\\s]+\\d{4}-\\d{2}-\\d{2}", "")
                .trim();
        return s.isEmpty() ? text.trim() : s;
    }

    private static String detectTaskType(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.contains("revise") || lower.contains("revision")) return "REVISION";
        if (lower.contains("practice") || lower.contains("pyq") || lower.contains("mcq")) return "PRACTICE";
        if (lower.contains("project") || lower.contains("build")) return "PROJECT";
        if (lower.contains("read")) return "READING";
        return "STUDY";
    }

    private static int parseMinutesCell(String minVal, String hourVal) {
        try {
            if (!minVal.isBlank()) return Math.max(5, (int) Math.round(Double.parseDouble(minVal)));
            if (!hourVal.isBlank()) return Math.max(5, (int) Math.round(Double.parseDouble(hourVal) * 60.0));
        } catch (NumberFormatException ignored) {}
        return 60;
    }

    private static boolean parseBoolCell(String val) {
        String v = val.toLowerCase(Locale.ROOT).trim();
        return v.equals("true") || v.equals("yes") || v.equals("y") || v.equals("1");
    }

    private static LocalDate parseDateCell(String val) {
        try {
            return val.isBlank() ? null : LocalDate.parse(val.trim());
        } catch (Exception ignored) {
            return null;
        }
    }

    private static String valueAt(List<String> row, Integer idx, String fallback) {
        if (idx == null || idx < 0 || idx >= row.size()) return fallback;
        String val = row.get(idx);
        return (val == null || val.isBlank()) ? fallback : val.trim();
    }

    private static String cleanName(String name) {
        return (name == null || name.isBlank()) ? "Imported Roadmap" : name.trim();
    }

    private static MutablePhase ensurePhase(List<MutablePhase> phases, String name) {
        if (!phases.isEmpty()) return phases.get(phases.size() - 1);
        MutablePhase p = new MutablePhase(name);
        phases.add(p);
        return p;
    }

    private static MutableSubject ensureSubject(MutablePhase phase, String name) {
        if (!phase.subjects.isEmpty()) return phase.subjects.get(phase.subjects.size() - 1);
        MutableSubject s = new MutableSubject(name);
        phase.subjects.add(s);
        return s;
    }

    private static final class MutablePhase {
        final String name;
        final List<MutableSubject> subjects = new ArrayList<>();
        MutablePhase(String name) { this.name = name; }
        DocumentDtos.ParsedPhase toDto() {
            return new DocumentDtos.ParsedPhase(name, subjects.stream().map(MutableSubject::toDto).toList());
        }
    }

    private static final class MutableSubject {
        final String name;
        final List<MutableTopic> topics = new ArrayList<>();
        MutableSubject(String name) { this.name = name; }
        DocumentDtos.ParsedSubject toDto() {
            return new DocumentDtos.ParsedSubject(name, topics.stream().map(MutableTopic::toDto).toList());
        }
    }

    private static final class MutableTopic {
        final String name;
        final int estimatedMinutes;
        final boolean practiceRequired;
        final boolean revisionRequired;
        final LocalDate deadline;
        final List<DocumentDtos.ParsedSubtopic> subtopics = new ArrayList<>();
        final List<DocumentDtos.ParsedTask> tasks = new ArrayList<>();
        MutableTopic(String name, int estimatedMinutes, boolean practiceRequired, boolean revisionRequired, LocalDate deadline) {
            this.name = name;
            this.estimatedMinutes = estimatedMinutes;
            this.practiceRequired = practiceRequired;
            this.revisionRequired = revisionRequired;
            this.deadline = deadline;
        }
        DocumentDtos.ParsedTopic toDto() {
            return new DocumentDtos.ParsedTopic(
                    name, estimatedMinutes, practiceRequired, revisionRequired, deadline, subtopics, tasks
            );
        }
    }
}

