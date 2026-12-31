package com.orbit.tracking;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SessionDurationCalculatorTest {

    private SessionEvent ev(String type, Instant at) {
        SessionEvent e = new SessionEvent();
        e.setEventType(type);
        e.setEventAt(at);
        return e;
    }

    @Test
    void excludesPausedTimeFromActiveSeconds() {
        Instant t0 = Instant.parse("2026-12-31T08:00:00Z");
        List<SessionEvent> events = List.of(
                ev("START", t0),
                ev("PAUSE", t0.plusSeconds(600)),   // 10m active
                ev("RESUME", t0.plusSeconds(1200)), // 10m paused
                ev("STOP", t0.plusSeconds(2400))    // 20m active
        );

        SessionDurationCalculator.Totals totals = SessionDurationCalculator.calculate(events, t0.plusSeconds(3000));
        assertThat(totals.activeSeconds()).isEqualTo(1800); // 30m active only
        assertThat(totals.pausedSeconds()).isEqualTo(600);  // 10m paused excluded
        assertThat(totals.interruptions()).isEqualTo(1);
    }

    @Test
    void computesRunningTailFromServerNow() {
        Instant t0 = Instant.parse("2026-12-31T08:00:00Z");
        List<SessionEvent> events = List.of(ev("START", t0));

        SessionDurationCalculator.Totals totals = SessionDurationCalculator.calculate(events, t0.plusSeconds(125));
        assertThat(totals.activeSeconds()).isEqualTo(125);
        assertThat(totals.pausedSeconds()).isEqualTo(0);
    }
}

