package com.orbit.revision;

import java.time.LocalDate;

/**
 * Deterministic spaced repetition scheduler (1 -> 3 -> 7 -> 14 -> 30 -> 60 days).
 * Low confidence (<= 2) resets to 1 day; customIntervalDays always takes precedence.
 */
public final class SpacedRepetitionScheduler {
    private static final int[] DEFAULT_LADDER = {1, 3, 7, 14, 30, 60};

    private SpacedRepetitionScheduler() {}

    public record ScheduleOutcome(int intervalDays, LocalDate nextReviewDate) {}

    public static ScheduleOutcome next(
            LocalDate revisedDate,
            int previousRevisionCount,
            int confidenceRating,
            Integer customIntervalDays
    ) {
        int interval;
        if (customIntervalDays != null && customIntervalDays > 0) {
            interval = customIntervalDays;
        } else if (confidenceRating <= 2) {
            interval = 1;
        } else {
            int idx = Math.min(Math.max(0, previousRevisionCount), DEFAULT_LADDER.length - 1);
            interval = DEFAULT_LADDER[idx];
        }
        return new ScheduleOutcome(interval, revisedDate.plusDays(interval));
    }
}

