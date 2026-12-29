package com.olp.userservice.service;

import com.olp.userservice.repository.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;

/** Xóa refresh token đã hết hạn quá 1 ngày, mỗi giờ một lần. */
@Slf4j
@Component
@RequiredArgsConstructor
public class RefreshTokenCleanupJob {

    private final RefreshTokenRepository repository;
    private final Clock clock;

    @Scheduled(fixedDelayString = "PT1H", initialDelayString = "PT5M")
    @Transactional
    public void cleanup() {
        int deleted = repository.deleteExpired(clock.instant().minus(Duration.ofDays(1)));
        if (deleted > 0) {
            log.info("Đã xóa {} refresh token hết hạn", deleted);
        }
    }
}
