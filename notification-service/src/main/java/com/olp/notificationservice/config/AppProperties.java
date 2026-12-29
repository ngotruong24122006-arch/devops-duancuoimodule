package com.olp.notificationservice.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/** app.mail.* : bật/tắt email, người gửi, số lần thử tối đa. */
@ConfigurationProperties(prefix = "app.mail")
public class AppProperties {

    private boolean enabled = false;
    private String from = "no-reply@olp.local";
    private int maxAttempts = 5;
    private Duration baseDelay = Duration.ofSeconds(30);
    private Duration maxDelay = Duration.ofHours(1);

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public String getFrom() { return from; }
    public void setFrom(String from) { this.from = from; }
    public int getMaxAttempts() { return maxAttempts; }
    public void setMaxAttempts(int maxAttempts) { this.maxAttempts = maxAttempts; }
    public Duration getBaseDelay() { return baseDelay; }
    public void setBaseDelay(Duration baseDelay) { this.baseDelay = baseDelay; }
    public Duration getMaxDelay() { return maxDelay; }
    public void setMaxDelay(Duration maxDelay) { this.maxDelay = maxDelay; }
}
