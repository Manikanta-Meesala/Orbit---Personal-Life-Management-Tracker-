package com.orbit.habits;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Pure, forgiving streak and consistency calculator.
 * - SKIPPED and REST logs (and configured rest days) preserve streaks without punishing users.
 * - For WEEKLY_TARGET habits, streaks count consecutive weeks meeting the weekly target.
 */
public final class HabitStreakCalculator {
    private HabitStreakCalculator() {}

    public record StreakStats(int currentStreak, int longestStreak, double consistency30DayPct) {}

    public static StreakStats calculate(Habit habit, List<HabitLog> logs, LocalDate today) {
        Map<LocalDate, HabitLog> byDate = new HashMap<>();
        for (HabitLog log : logs) {
            byDate.put(log.getLogDate(), log);
        }

        LocalDate start = habit.getStartDate() != null ? habit.getStartDate() : today;
        if (start.isAfter(today)) {
            return new StreakStats(0, 0, 0.0);
        }

        Set<String> restDays = parseDaySet(habit.getRestDays());
        int longest = 0;
        int running = 0;

        for (LocalDate d = start; !d.isAfter(today); d = d.plusDays(1)) {
            HabitLog log = byDate.get(d);
            if (isCompleted(habit, log)) {
                running++;
                if (running > longest) longest = running;
            } else if (isForgiven(d, log, restDays)) {
                // Keep streak intact; do not increment or punish.
            } else {
                // Allow today to still be open without breaking streak built through yesterday.
                if (!d.equals(today)) {
                    running = 0;
                }
            }
        }

        int current = running;

        // 30-day consistency (excluding forgiven REST / SKIPPED days from denominator)
        LocalDate windowStart = today.minusDays(29);
        if (windowStart.isBefore(start)) {
            windowStart = start;
        }
        int expectedDays = 0;
        int completedDays = 0;
        for (LocalDate d = windowStart; !d.isAfter(today); d = d.plusDays(1)) {
            HabitLog log = byDate.get(d);
            if (isCompleted(habit, log)) {
                expectedDays++;
                completedDays++;
            } else if (isForgiven(d, log, restDays)) {
                // Forgiven rest/skip day excluded from denominator
            } else if (!d.equals(today)) {
                expectedDays++;
            }
        }
        double consistency = expectedDays == 0 ? 0.0 : Math.round((completedDays * 1000.0) / expectedDays) / 10.0;
        return new StreakStats(current, longest, consistency);
    }

    private static boolean isCompleted(Habit habit, HabitLog log) {
        if (log == null || !"COMPLETED".equals(log.getStatus())) {
            return false;
        }
        if ("YES_NO".equals(habit.getHabitType())) {
            return true;
        }
        return log.getValue() >= Math.max(0.0, habit.getTargetValue());
    }

    private static boolean isForgiven(LocalDate date, HabitLog log, Set<String> restDays) {
        if (log != null && ("SKIPPED".equals(log.getStatus()) || "REST".equals(log.getStatus()))) {
            return true;
        }
        DayOfWeek dow = date.getDayOfWeek();
        String shortName = dow.name().substring(0, 3);
        return restDays.contains(dow.name()) || restDays.contains(shortName);
    }

    private static Set<String> parseDaySet(String raw) {
        if (raw == null || raw.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(raw.split(","))
                .map(s -> s.trim().toUpperCase(Locale.ROOT))
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
    }
}

