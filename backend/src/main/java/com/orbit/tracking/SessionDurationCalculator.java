package com.orbit.tracking;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

/**
 * Pure server-authoritative duration calculator derived solely from persisted UTC session events.
 * Paused intervals are NEVER counted as active seconds.
 */
public final class SessionDurationCalculator {
    private SessionDurationCalculator() {}

    public record Totals(long activeSeconds, long pausedSeconds, int interruptions) {}

    public static Totals calculate(List<SessionEvent> events, Instant asOf) {
        List<SessionEvent> sorted = events.stream()
                .sorted(Comparator.comparing(SessionEvent::getEventAt))
                .toList();

        long active = 0;
        long paused = 0;
        int interruptions = 0;

        String state = null;
        Instant lastAt = null;

        for (SessionEvent ev : sorted) {
            if (lastAt != null && ev.getEventAt().isAfter(lastAt)) {
                long delta = Duration.between(lastAt, ev.getEventAt()).getSeconds();
                if ("RUNNING".equals(state)) active += delta;
                else if ("PAUSED".equals(state)) paused += delta;
            }
            switch (ev.getEventType()) {
                case "START", "RESUME" -> state = "RUNNING";
                case "PAUSE" -> {
                    state = "PAUSED";
                    interruptions++;
                }
                case "STOP" -> state = "STOPPED";
                default -> {}
            }
            lastAt = ev.getEventAt();
        }

        if (lastAt != null && asOf != null && asOf.isAfter(lastAt)) {
            long tail = Duration.between(lastAt, asOf).getSeconds();
            if ("RUNNING".equals(state)) active += tail;
            else if ("PAUSED".equals(state)) paused += tail;
        }

        return new Totals(Math.max(0, active), Math.max(0, paused), interruptions);
    }
}

