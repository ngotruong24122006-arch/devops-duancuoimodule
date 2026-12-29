package com.olp.notificationservice.config;

import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

/**
 * Lỗi tạm thời được thử lại 3 lần (cách nhau 1 giây); hết lần thử, hoặc payload hỏng (IllegalArgumentException,
 * không thử lại), bản ghi được chuyển sang topic notification.dlq để điều tra - không chặn consumer.
 */
@Configuration
public class KafkaConsumerConfig {

    public static final String DLQ_TOPIC = "notification.dlq";

    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaOperations<Object, Object> template) {
        DeadLetterPublishingRecoverer recoverer =
                new DeadLetterPublishingRecoverer(template, (record, ex) -> new TopicPartition(DLQ_TOPIC, 0));
        DefaultErrorHandler handler = new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 3L));
        handler.addNotRetryableExceptions(IllegalArgumentException.class);
        return handler;
    }
}
