package com.orbit.revision;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class SpacedRepetitionSchedulerTest {

    @Test
    void escalatesIntervalsOnGoodConfidence() {
        LocalDate base = LocalDate.of(2026, 12, 31);
        assertThat(SpacedRepetitionScheduler.next(base, 0, 4, null).intervalDays()).isEqualTo(1);
        assertThat(SpacedRepetitionScheduler.next(base, 1, 4, null).intervalDays()).isEqualTo(3);
        assertThat(SpacedRepetitionScheduler.next(base, 2, 5, null).intervalDays()).isEqualTo(7);
        assertThat(SpacedRepetitionScheduler.next(base, 3, 4, null).intervalDays()).isEqualTo(14);
        assertThat(SpacedRepetitionScheduler.next(base, 4, 4, null).intervalDays()).isEqualTo(30);
    }

    @Test
    void resetsOnLowConfidenceAndRespectsCustomInterval() {
        LocalDate base = LocalDate.of(2026, 12, 31);
        assertThat(SpacedRepetitionScheduler.next(base, 4, 2, null).intervalDays()).isEqualTo(1);
        assertThat(SpacedRepetitionScheduler.next(base, 4, 2, 5).intervalDays()).isEqualTo(5);
    }
}

