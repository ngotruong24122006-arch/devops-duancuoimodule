package com.olp.assessmentservice.outbox;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Định kỳ gửi các sự kiện chưa publish lên Kafka theo đúng thứ tự id. Gặp lỗi thì dừng lượt này
 * (giữ thứ tự) và thử lại ở lượt sau, nên đảm bảo at-least-once; consumer phải idempotent.
 */
@Component
public class OutboxPublisher {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);
    private static final int BATCH = 50;

    private final OutboxRepository repository;
    private final KafkaTemplate<String, String> kafka;
    private final Clock clock;

    public OutboxPublisher(OutboxRepository repository, KafkaTemplate<String, String> kafka, Clock clock) {
        this.repository = repository;
        this.kafka = kafka;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${app.outbox.poll-interval:PT1S}")
    @Transactional
    public void publishPending() {
        List<OutboxEvent> pending = repository.lockPending(BATCH);
        for (OutboxEvent event : pending) {
            try {
                kafka.send(event.getTopic(), event.getEventKey(), event.getPayload()).get(10, TimeUnit.SECONDS);
                event.setPublishedAt(clock.instant());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception e) {
                event.setAttempts(event.getAttempts() + 1);
                log.warn("Gửi outbox event {} lên topic {} thất bại (lần {}): {}", event.getEventId(),
                        event.getTopic(), event.getAttempts(), e.toString());
                return;
            }
        }
    }

    @Scheduled(cron = "${app.outbox.cleanup-cron:0 30 3 * * *}")
    @Transactional
    public void cleanup() {
        int deleted = repository.deletePublishedBefore(Instant.now().minus(Duration.ofDays(7)));
        if (deleted > 0) {
            log.info("Đã dọn {} outbox event cũ", deleted);
        }
    }
}
