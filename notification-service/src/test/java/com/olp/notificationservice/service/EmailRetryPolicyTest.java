package com.olp.notificationservice.service;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class EmailRetryPolicyTest {

    private final Duration base = Duration.ofSeconds(30);
    private final Duration max = Duration.ofHours(1);

    @Test
    void backsOffExponentially() {
        assertThat(EmailRetryPolicy.delayAfter(1, base, max)).isEqualTo(Duration.ofSeconds(30));
        assertThat(EmailRetryPolicy.delayAfter(2, base, max)).isEqualTo(Duration.ofSeconds(60));
        assertThat(EmailRetryPolicy.delayAfter(3, base, max)).isEqualTo(Duration.ofSeconds(120));
    }

    @Test
    void cappedAtMaxAndSafeForHugeAttempts() {
        assertThat(EmailRetryPolicy.delayAfter(10, base, max)).isEqualTo(max);
        assertThat(EmailRetryPolicy.delayAfter(1000, base, max)).isEqualTo(max);
        assertThat(EmailRetryPolicy.delayAfter(0, base, max)).isEqualTo(base);
    }
}
