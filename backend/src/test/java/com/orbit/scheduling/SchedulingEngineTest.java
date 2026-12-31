package com.orbit.scheduling;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class SchedulingEngineTest {

    private SchedulePreferences prefs(LocalTime wake, LocalTime bed, int maxSession, int breakMins) {
        SchedulePreferences p = new SchedulePreferences();
        p.setWakeTime(wake);
        p.setBedTime(bed);
        p.setMaxSessionMinutes(maxSession);
        p.setBreakMinutes(breakMins);
        return p;
    }

    @Test
    void respectsProtectedIntervalsChunksLongSessionsAndNeverOverlaps() {
        LocalDate date = LocalDate.of(2026, 12, 31);
        SchedulePreferences p = prefs(LocalTime.of(8, 0), LocalTime.of(13, 0), 60, 10);

        List<SchedulingEngine.TimeInterval> busy = List.of(
                new SchedulingEngine.TimeInterval(LocalTime.of(9, 0), LocalTime.of(10, 0))
        );
        List<SchedulingEngine.Candidate> candidates = List.of(
                new SchedulingEngine.Candidate(
                        UUID.randomUUID(), null, null, "Deep DBMS Study", "LEARNING", "ACTIVITY",
                        120, "HIGH", date.plusDays(2), false, false, false, true
                )
        );

        SchedulingEngine.EngineResult res = SchedulingEngine.generate(date, "BALANCED", p, busy, candidates);
        assertThat(res.placed()).hasSize(2);
        assertThat(res.placed().get(0).start()).isEqualTo(LocalTime.of(8, 0));
        assertThat(res.placed().get(0).end()).isEqualTo(LocalTime.of(9, 0));
        // Skips protected 09:00-10:00 block cleanly!
        assertThat(res.placed().get(1).start()).isEqualTo(LocalTime.of(10, 0));
        assertThat(res.placed().get(1).end()).isEqualTo(LocalTime.of(11, 0));
        assertThat(res.overflow()).isEmpty();
    }

    @Test
    void allSixStrategiesScoreAndOrderDeterministically() {
        LocalDate date = LocalDate.of(2026, 12, 31);
        SchedulePreferences p = prefs(LocalTime.of(6, 0), LocalTime.of(22, 0), 60, 10);

        SchedulingEngine.Candidate deadlineTask = new SchedulingEngine.Candidate(
                UUID.randomUUID(), null, null, "Urgent Assignment", "TASK", "ACTIVITY",
                45, "MEDIUM", date.plusDays(1), false, false, false, true
        );
        SchedulingEngine.Candidate fitnessTask = new SchedulingEngine.Candidate(
                UUID.randomUUID(), null, null, "Chest Workout", "FITNESS", "ACTIVITY",
                60, "MEDIUM", null, false, false, false, true
        );

        SchedulingEngine.EngineResult deadlineRes = SchedulingEngine.generate(
                date, "DEADLINE_FOCUSED", p, List.of(), List.of(fitnessTask, deadlineTask)
        );
        assertThat(deadlineRes.placed().get(0).title()).isEqualTo("Urgent Assignment");

        SchedulingEngine.EngineResult fitnessRes = SchedulingEngine.generate(
                date, "FITNESS_FOCUSED", p, List.of(), List.of(deadlineTask, fitnessTask)
        );
        assertThat(fitnessRes.placed().get(0).title()).isEqualTo("Chest Workout");

        for (String strategy : List.of(
                "BALANCED", "DEADLINE_FOCUSED", "PRIORITY_FOCUSED",
                "LEARNING_FOCUSED", "FITNESS_FOCUSED", "CUSTOM"
        )) {
            assertThat(SchedulingEngine.generate(date, strategy, p, List.of(), List.of(deadlineTask, fitnessTask)).placed())
                    .hasSize(2);
        }
    }

    @Test
    void unmetPrerequisitesAndOverflowAreReportedNeverDropped() {
        LocalDate date = LocalDate.of(2026, 12, 31);
        SchedulePreferences p = prefs(LocalTime.of(8, 0), LocalTime.of(9, 0), 60, 0);

        List<SchedulingEngine.Candidate> candidates = List.of(
                new SchedulingEngine.Candidate(
                        null, UUID.randomUUID(), null, "Advanced DP", "LEARNING", "ROADMAP_TOPIC",
                        60, "HIGH", null, false, false, false, false // prerequisite NOT met
                ),
                new SchedulingEngine.Candidate(
                        UUID.randomUUID(), null, null, "Task A", "TASK", "ACTIVITY",
                        60, "MEDIUM", null, false, false, false, true
                ),
                new SchedulingEngine.Candidate(
                        UUID.randomUUID(), null, null, "Task B", "TASK", "ACTIVITY",
                        60, "LOW", null, false, false, false, true
                )
        );

        SchedulingEngine.EngineResult res = SchedulingEngine.generate(date, "BALANCED", p, List.of(), candidates);
        assertThat(res.placed()).hasSize(1);
        assertThat(res.overflow()).hasSize(2);
        assertThat(res.conflicts()).anyMatch(c -> "OVERLOAD".equals(c.type()));
    }

    @Test
    void detectsOverlappingScheduleItems() {
        ScheduleItem a = new ScheduleItem();
        a.setId(UUID.randomUUID());
        a.setTitle("Block A");
        a.setStartTime(LocalTime.of(10, 0));
        a.setEndTime(LocalTime.of(11, 30));

        ScheduleItem b = new ScheduleItem();
        b.setId(UUID.randomUUID());
        b.setTitle("Block B");
        b.setStartTime(LocalTime.of(11, 0));
        b.setEndTime(LocalTime.of(12, 0));

        assertThat(SchedulingEngine.detectOverlaps(List.of(a, b)))
                .hasSize(1)
                .first()
                .extracting(SchedulingDtos.ConflictDto::type)
                .isEqualTo("OVERLAP");
    }
}

