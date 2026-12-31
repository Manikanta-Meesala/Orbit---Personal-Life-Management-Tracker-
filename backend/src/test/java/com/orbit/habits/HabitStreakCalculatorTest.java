package com.orbit.habits;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class HabitStreakCalculatorTest {

    private Habit habit(String type, double target, LocalDate start, String restDays) {
        Habit h = new Habit();
        h.setHabitType(type);
        h.setTargetValue(target);
        h.setStartDate(start);
        h.setRestDays(restDays);
        return h;
    }

    private HabitLog log(LocalDate date, String status, double value) {
        HabitLog l = new HabitLog();
        l.setLogDate(date);
        l.setStatus(status);
        l.setValue(value);
        return l;
    }

    @Test
    void calculatesStreakPreservingSkippedAndRestDays() {
        LocalDate start = LocalDate.of(2026, 12, 20); // Sunday
        LocalDate today = LocalDate.of(2026, 12, 24); // Thursday
        Habit h = habit("YES_NO", 1, start, "SUNDAY");

        List<HabitLog> logs = List.of(
                // Dec 20 is rest day (Sunday) -> forgiven
                log(LocalDate.of(2026, 12, 21), "COMPLETED", 1),
                log(LocalDate.of(2026, 12, 22), "SKIPPED", 0), // forgiven, does not break streak
                log(LocalDate.of(2026, 12, 23), "COMPLETED", 1),
                log(LocalDate.of(2026, 12, 24), "COMPLETED", 1)
        );

        HabitStreakCalculator.StreakStats stats = HabitStreakCalculator.calculate(h, logs, today);
        assertThat(stats.currentStreak()).isEqualTo(3);
        assertThat(stats.longestStreak()).isEqualTo(3);
        assertThat(stats.consistency30DayPct()).isEqualTo(100.0);
    }

    @Test
    void numericalHabitRequiresMeetingTargetValue() {
        LocalDate start = LocalDate.of(2026, 12, 21);
        LocalDate today = LocalDate.of(2026, 12, 23);
        Habit h = habit("NUMERICAL", 20, start, null);

        List<HabitLog> logs = List.of(
                log(LocalDate.of(2026, 12, 21), "COMPLETED", 25),
                log(LocalDate.of(2026, 12, 22), "COMPLETED", 10), // below target -> breaks streak
                log(LocalDate.of(2026, 12, 23), "COMPLETED", 20)
        );

        HabitStreakCalculator.StreakStats stats = HabitStreakCalculator.calculate(h, logs, today);
        assertThat(stats.currentStreak()).isEqualTo(1);
        assertThat(stats.longestStreak()).isEqualTo(1);
        assertThat(stats.consistency30DayPct()).isBetween(66.0, 67.0);
    }

    @Test
    void openTodayDoesNotBreakExistingStreak() {
        LocalDate start = LocalDate.of(2026, 12, 21);
        LocalDate today = LocalDate.of(2026, 12, 23);
        Habit h = habit("YES_NO", 1, start, null);

        List<HabitLog> logs = List.of(
                log(LocalDate.of(2026, 12, 21), "COMPLETED", 1),
                log(LocalDate.of(2026, 12, 22), "COMPLETED", 1)
        );

        HabitStreakCalculator.StreakStats stats = HabitStreakCalculator.calculate(h, logs, today);
        assertThat(stats.currentStreak()).isEqualTo(2);
        assertThat(stats.consistency30DayPct()).isEqualTo(100.0);
    }
}

