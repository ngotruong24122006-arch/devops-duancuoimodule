package com.olp.notificationservice.service;

import java.time.Duration;

/** Lùi thời gian thử lại theo cấp số nhân: base, 2*base, 4*base ... tối đa max. */
public final class EmailRetryPolicy {

    private EmailRetryPolicy() {
    }

    /** @param attempt số lần đã thử thất bại (>= 1) */
    public static Duration delayAfter(int attempt, Duration base, Duration max) {
        int exponent = Math.min(Math.max(attempt - 1, 0), 20);
        long millis = base.toMillis() * (1L << exponent);
        return Duration.ofMillis(Math.min(millis, max.toMillis()));
    }
}
