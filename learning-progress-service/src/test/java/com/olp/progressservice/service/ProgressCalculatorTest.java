package com.olp.progressservice.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ProgressCalculatorTest {

    @Test
    void zeroWhenNothingDoneOrNoLessons() {
        assertThat(ProgressCalculator.percent(0, 10)).isZero();
        assertThat(ProgressCalculator.percent(5, 0)).isZero();
        assertThat(ProgressCalculator.percent(-1, 10)).isZero();
    }

    @Test
    void roundsDownAndOnlyReaches100WhenAllDone() {
        assertThat(ProgressCalculator.percent(1, 3)).isEqualTo(33);
        assertThat(ProgressCalculator.percent(2, 3)).isEqualTo(66);
        assertThat(ProgressCalculator.percent(3, 3)).isEqualTo(100);
        assertThat(ProgressCalculator.percent(199, 200)).isEqualTo(99);
    }

    @Test
    void cappedAt100WhenLessonsWereDeleted() {
        assertThat(ProgressCalculator.percent(12, 10)).isEqualTo(100);
    }
}
