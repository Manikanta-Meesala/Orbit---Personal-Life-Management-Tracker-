package com.orbit.documents;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class HeuristicRoadmapParserTest {

    @Test
    void parsesMarkdownHierarchyDurationsAndFlags() {
        String md = """
                # Phase 1: Core CS
                ## DBMS
                ### ER Modeling (2h) [practice] due: 2027-01-15
                - Normalization (90m)
                  - Functional Dependencies (30m)
                    - Solve 20 PYQs [practice]
                - Normalization (1h)
                """;

        HeuristicRoadmapParser.ParseOutput out = HeuristicRoadmapParser.parseText("GATE CSE", "Exam", md);
        assertThat(out.preview().roadmapName()).isEqualTo("GATE CSE");
        assertThat(out.preview().phases()).hasSize(1);
        assertThat(out.preview().phases().get(0).subjects()).hasSize(1);

        List<DocumentDtos.ParsedTopic> topics = out.preview().phases().get(0).subjects().get(0).topics();
        assertThat(topics).hasSize(3);

        DocumentDtos.ParsedTopic er = topics.get(0);
        assertThat(er.name()).isEqualTo("ER Modeling");
        assertThat(er.estimatedMinutes()).isEqualTo(120);
        assertThat(er.practiceRequired()).isTrue();
        assertThat(er.deadline()).isEqualTo(LocalDate.of(2027, 1, 15));

        DocumentDtos.ParsedTopic norm = topics.get(1);
        assertThat(norm.subtopics()).hasSize(1);
        assertThat(norm.tasks()).hasSize(1);
        assertThat(norm.tasks().get(0).taskType()).isEqualTo("PRACTICE");

        // Duplicate topic warning flagged
        assertThat(out.warnings()).anyMatch(w -> w.toLowerCase().contains("duplicate"));
    }

    @Test
    void parsesCsvRowsIntoPhasesSubjectsAndTopics() {
        List<List<String>> rows = List.of(
                List.of("Phase", "Subject", "Topic", "Subtopic", "Minutes", "Practice", "Revision", "Deadline"),
                List.of("Phase 1", "Java", "Collections", "HashMap", "90", "yes", "yes", "2027-02-01"),
                List.of("Phase 1", "Java", "Streams API", "Collectors", "60", "false", "true", "")
        );

        HeuristicRoadmapParser.ParseOutput out = HeuristicRoadmapParser.parseTabular("Java Full Stack", "Career", rows);
        assertThat(out.preview().phases()).hasSize(1);
        assertThat(out.preview().phases().get(0).subjects().get(0).topics()).hasSize(2);
        DocumentDtos.ParsedTopic first = out.preview().phases().get(0).subjects().get(0).topics().get(0);
        assertThat(first.estimatedMinutes()).isEqualTo(90);
        assertThat(first.practiceRequired()).isTrue();
        assertThat(first.subtopics()).hasSize(1);
        assertThat(first.deadline()).isEqualTo(LocalDate.of(2027, 2, 1));
    }
}

