package com.olp.progressservice.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.olp.common.web.correlation.CorrelationId;
import com.olp.common.web.event.EventEnvelope;
import com.olp.common.web.event.EventReader;
import com.olp.progressservice.dto.EnrollmentPayload;
import com.olp.progressservice.processed.ProcessedEvent;
import com.olp.progressservice.processed.ProcessedEventRepository;
import com.olp.progressservice.service.ProgressService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

/**
 * enrollment.created -> khởi tạo tiến độ khóa học. Idempotent theo eventId.
 */
@Component
@RequiredArgsConstructor
public class EnrollmentEventsListener {

    private final ObjectMapper mapper;
    private final ProgressService progress;
    private final ProcessedEventRepository processed;
    private final Clock clock;

    @KafkaListener(topics = "enrollment.created", groupId = "learning-progress-service")
    @Transactional
    public void onEnrollmentCreated(String payload) {
        EventEnvelope envelope = EventReader.envelope(mapper, payload);
        CorrelationId.set(envelope.correlationId() != null ? envelope.correlationId() : envelope.eventId());
        try {
            if (processed.existsById(envelope.eventId())) {
                return;
            }
            EnrollmentPayload data = EventReader.data(mapper, envelope, EnrollmentPayload.class);
            if (data.studentId() == null || data.courseId() == null) {
                throw new IllegalArgumentException("Thiếu studentId/courseId");
            }
            progress.onEnrolled(data.studentId(), data.courseId());
            processed.save(new ProcessedEvent(envelope.eventId(), clock.instant()));
        } finally {
            CorrelationId.clear();
        }
    }
}
