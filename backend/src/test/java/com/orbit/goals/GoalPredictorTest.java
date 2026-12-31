package com.orbit.goals;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class GoalPredictorTest {

    private Goal baseGoal(LocalDate start, LocalDate target, int progress, String status) {
        Goal g = new Goal();
        g.setId(UUID.randomUUID());
        g.setStartDate(start);
        g.setTargetDate(target);
        g.setProgressPercent(progress);
        g.setStatus(status);
        return g;
    }

    @Test
    void reportsOnTrackWhenPaceBeatsDeadline() {
        LocalDate today = LocalDate.of(2026, 12, 10);
        Goal g = baseGoal(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 20), 60, "ACTIVE");

        GoalDtos.GoalPredictionResponse pred = GoalPredictor.predict(g, today);
        assertThat(pred.assessment()).isEqualTo("ON_TRACK");
        assertThat(pred.daysRemaining()).isEqualTo(10);
        assertThat(pred.projectedCompletionDate()).isNotNull();
    }

    @Test
    void reportsOverdueWhenPastTargetDate() {
        LocalDate today = LocalDate.of(2026, 12, 20);
        Goal g = baseGoal(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 15), 40, "ACTIVE");

        GoalDtos.GoalPredictionResponse pred = GoalPredictor.predict(g, today);
        assertThat(pred.assessment()).isEqualTo("OVERDUE");
        assertThat(pred.daysRemaining()).isEqualTo(-5);
    }

    @Test
    void reportsCompletedWhenStatusOrProgressComplete() {
        LocalDate today = LocalDate.of(2026, 12, 20);
        Goal g = baseGoal(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 30), 100, "ACTIVE");

        GoalDtos.GoalPredictionResponse pred = GoalPredictor.predict(g, today);
        assertThat(pred.assessment()).isEqualTo("COMPLETED");
    }
}

