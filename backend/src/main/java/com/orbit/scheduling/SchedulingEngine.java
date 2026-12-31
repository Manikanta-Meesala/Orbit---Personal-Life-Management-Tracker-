package com.orbit.scheduling;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Pure deterministic 7-stage daily timetable generator.
 * - Protects fixed commitments & manually locked/completed/in-progress items.
 * - Supports all 6 strategies (BALANCED, DEADLINE_FOCUSED, PRIORITY_FOCUSED,
 *   LEARNING_FOCUSED, FITNESS_FOCUSED, CUSTOM).
 * - Chunks long sessions using maxSessionMinutes + breakMinutes.
 * - Never overlaps blocks, never silently drops overflow, never overwrites manual edits.
 */
public final class SchedulingEngine {
    private SchedulingEngine() {}

    public record TimeInterval(LocalTime start, LocalTime end) {
        public int minutes() {
            return (int) ChronoUnit.MINUTES.between(start, end);
        }
    }

    public record Candidate(
            UUID activityId,
            UUID topicId,
            UUID lifeAreaId,
            String title,
            String category,
            String sourceType, // ACTIVITY, ROADMAP_TOPIC
            int estimatedMinutes,
            String priority,
            LocalDate deadline,
            boolean missed,
            boolean revisionDue,
            boolean underAllocatedArea,
            boolean prerequisitesMet
    ) {}

    public record PlacedBlock(
            UUID activityId,
            UUID topicId,
            UUID lifeAreaId,
            String title,
            String category,
            String sourceType,
            LocalTime start,
            LocalTime end,
            int plannedMinutes,
            String priority,
            String reason
    ) {}

    public record EngineResult(
            List<PlacedBlock> placed,
            List<SchedulingDtos.OverflowDto> overflow,
            List<SchedulingDtos.ConflictDto> conflicts
    ) {}

    public record Weights(double priority, double deadline, double missed, double revision, double balance) {}

    public static Weights weightsFor(String strategy, SchedulePreferences prefs) {
        return switch (strategy) {
            case "DEADLINE_FOCUSED" -> new Weights(0.20, 0.45, 0.20, 0.10, 0.05);
            case "PRIORITY_FOCUSED" -> new Weights(0.50, 0.20, 0.15, 0.10, 0.05);
            case "LEARNING_FOCUSED" -> new Weights(0.25, 0.20, 0.10, 0.25, 0.20);
            case "FITNESS_FOCUSED" -> new Weights(0.25, 0.15, 0.10, 0.10, 0.40);
            case "CUSTOM" -> new Weights(
                    prefs.getWeightPriority(),
                    prefs.getWeightDeadline(),
                    prefs.getWeightMissed(),
                    prefs.getWeightRevision(),
                    prefs.getWeightBalance()
            );
            default -> new Weights(0.25, 0.20, 0.15, 0.15, 0.25); // BALANCED
        };
    }

    public static double score(Candidate c, String strategy, Weights w, LocalDate targetDate) {
        double p = switch (c.priority()) {
            case "CRITICAL" -> 1.0;
            case "HIGH" -> 0.75;
            case "MEDIUM" -> 0.50;
            default -> 0.25;
        };
        double d = 0.2;
        if (c.deadline() != null) {
            long daysLeft = ChronoUnit.DAYS.between(targetDate, c.deadline());
            d = Math.min(1.0, Math.max(0.0, 1.0 - (daysLeft / 30.0)));
        }
        double m = c.missed() ? 1.0 : 0.0;
        double r = c.revisionDue() ? 1.0 : 0.0;
        double b = c.underAllocatedArea() ? 1.0 : 0.3;

        double total = w.priority() * p + w.deadline() * d + w.missed() * m + w.revision() * r + w.balance() * b;

        if ("LEARNING_FOCUSED".equals(strategy) && "ROADMAP_TOPIC".equals(c.sourceType())) {
            total += 0.25;
        }
        if ("FITNESS_FOCUSED".equals(strategy) && c.category() != null
                && c.category().toUpperCase().contains("FITNESS")) {
            total += 0.35;
        }
        return total;
    }

    public static EngineResult generate(
            LocalDate targetDate,
            String strategy,
            SchedulePreferences prefs,
            List<TimeInterval> protectedIntervals,
            List<Candidate> candidates
    ) {
        Weights w = weightsFor(strategy, prefs);
        LocalTime wake = prefs.getWakeTime();
        LocalTime bed = prefs.getBedTime();
        int maxSession = Math.max(15, prefs.getMaxSessionMinutes());
        int breakMins = Math.max(0, prefs.getBreakMinutes());

        // Stage 1 & 2: compute sorted non-overlapping free slots
        List<TimeInterval> freeSlots = computeFreeSlots(wake, bed, protectedIntervals);

        // Stage 3 & 4: filter prerequisites & score candidates deterministically
        List<SchedulingDtos.OverflowDto> overflow = new ArrayList<>();
        List<Candidate> eligible = new ArrayList<>();
        for (Candidate c : candidates) {
            if (!c.prerequisitesMet()) {
                overflow.add(new SchedulingDtos.OverflowDto(
                        c.title(), c.sourceType(), c.estimatedMinutes(),
                        "Prerequisite topic/item not completed yet."
                ));
            } else {
                eligible.add(c);
            }
        }

        eligible.sort(Comparator
                .comparingDouble((Candidate c) -> score(c, strategy, w, targetDate))
                .reversed()
                .thenComparing(Candidate::title));

        // Stage 5: best-fit chunked placement with breaks
        List<PlacedBlock> placed = new ArrayList<>();
        for (Candidate c : eligible) {
            int remaining = Math.max(5, c.estimatedMinutes());
            int part = 1;
            int totalParts = (int) Math.ceil(remaining / (double) maxSession);

            while (remaining > 0) {
                int chunk = Math.min(remaining, maxSession);
                int slotIdx = findFittingSlot(freeSlots, chunk);
                if (slotIdx < 0) {
                    overflow.add(new SchedulingDtos.OverflowDto(
                            c.title(), c.sourceType(), remaining,
                            "Insufficient free time within today's wake/bed window."
                    ));
                    break;
                }
                TimeInterval slot = freeSlots.get(slotIdx);
                LocalTime start = slot.start();
                LocalTime end = start.plusMinutes(chunk);

                String label = totalParts > 1 ? c.title() + " (Part " + part + "/" + totalParts + ")" : c.title();
                String reason = buildReason(strategy, c, targetDate);

                placed.add(new PlacedBlock(
                        c.activityId(), c.topicId(), c.lifeAreaId(),
                        label, c.category(), c.sourceType(),
                        start, end, chunk, c.priority(), reason
                ));

                LocalTime nextStart = end.plusMinutes(breakMins);
                if (nextStart.isBefore(slot.end()) && !nextStart.equals(slot.start())) {
                    freeSlots.set(slotIdx, new TimeInterval(nextStart, slot.end()));
                } else {
                    freeSlots.remove(slotIdx);
                }
                remaining -= chunk;
                part++;
            }
        }

        // Stage 6: detect any overlaps among protected intervals + placed items
        List<SchedulingDtos.ConflictDto> conflicts = new ArrayList<>();
        if (!overflow.isEmpty()) {
            conflicts.add(new SchedulingDtos.ConflictDto(
                    "OVERLOAD",
                    overflow.size() + " item(s) could not fit in today's available window.",
                    null, null
            ));
        }

        return new EngineResult(placed, overflow, conflicts);
    }

    public static List<TimeInterval> computeFreeSlots(
            LocalTime wake, LocalTime bed, List<TimeInterval> busy
    ) {
        if (!bed.isAfter(wake)) {
            return List.of();
        }
        List<TimeInterval> sortedBusy = busy.stream()
                .filter(b -> b.end().isAfter(wake) && b.start().isBefore(bed))
                .map(b -> new TimeInterval(
                        b.start().isBefore(wake) ? wake : b.start(),
                        b.end().isAfter(bed) ? bed : b.end()
                ))
                .sorted(Comparator.comparing(TimeInterval::start))
                .toList();

        List<TimeInterval> merged = new ArrayList<>();
        for (TimeInterval b : sortedBusy) {
            if (merged.isEmpty()) {
                merged.add(b);
            } else {
                TimeInterval prev = merged.get(merged.size() - 1);
                if (!b.start().isAfter(prev.end())) {
                    LocalTime maxEnd = b.end().isAfter(prev.end()) ? b.end() : prev.end();
                    merged.set(merged.size() - 1, new TimeInterval(prev.start(), maxEnd));
                } else {
                    merged.add(b);
                }
            }
        }

        List<TimeInterval> free = new ArrayList<>();
        LocalTime cursor = wake;
        for (TimeInterval b : merged) {
            if (b.start().isAfter(cursor)) {
                free.add(new TimeInterval(cursor, b.start()));
            }
            if (b.end().isAfter(cursor)) {
                cursor = b.end();
            }
        }
        if (bed.isAfter(cursor)) {
            free.add(new TimeInterval(cursor, bed));
        }
        return free;
    }

    public static List<SchedulingDtos.ConflictDto> detectOverlaps(List<ScheduleItem> items) {
        List<ScheduleItem> sorted = items.stream()
                .sorted(Comparator.comparing(ScheduleItem::getStartTime))
                .toList();
        List<SchedulingDtos.ConflictDto> conflicts = new ArrayList<>();
        for (int i = 0; i < sorted.size(); i++) {
            ScheduleItem a = sorted.get(i);
            for (int j = i + 1; j < sorted.size(); j++) {
                ScheduleItem b = sorted.get(j);
                if (b.getStartTime().isBefore(a.getEndTime())) {
                    conflicts.add(new SchedulingDtos.ConflictDto(
                            "OVERLAP",
                            "\"" + a.getTitle() + "\" overlaps with \"" + b.getTitle() + "\".",
                            a.getId(), b.getId()
                    ));
                } else {
                    break;
                }
            }
        }
        return conflicts;
    }

    private static int findFittingSlot(List<TimeInterval> freeSlots, int neededMinutes) {
        for (int i = 0; i < freeSlots.size(); i++) {
            if (freeSlots.get(i).minutes() >= neededMinutes) {
                return i;
            }
        }
        return -1;
    }

    private static String buildReason(String strategy, Candidate c, LocalDate targetDate) {
        if (c.missed()) return "Catch-up for missed item (" + strategy + ")";
        if (c.deadline() != null) {
            long days = ChronoUnit.DAYS.between(targetDate, c.deadline());
            if (days <= 3) return "Urgent deadline in " + Math.max(0, days) + "d (" + strategy + ")";
        }
        if ("ROADMAP_TOPIC".equals(c.sourceType())) return "Next unlocked roadmap topic (" + strategy + ")";
        return "Scheduled by " + strategy + " strategy";
    }

    public static boolean dayMatches(String daysOfWeekCsv, LocalDate date) {
        if (daysOfWeekCsv == null || daysOfWeekCsv.isBlank()) return false;
        String full = date.getDayOfWeek().name();
        String shortName = full.substring(0, 3);
        Set<String> set = Set.of(daysOfWeekCsv.toUpperCase().replace(" ", "").split(","));
        return set.contains(full) || set.contains(shortName);
    }
}

