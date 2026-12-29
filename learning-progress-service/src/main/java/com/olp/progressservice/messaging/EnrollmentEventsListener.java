package com.olp.progressservice.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.olp.common.web.event.EventEnvelope;
import com.olp.common.web.event.EventReader;
import com.olp.progressservice.dto.EnrollmentPayload;
import com.olp.progressservice.processed.ProcessedEvent;
import com.olp.progressservice.processed.ProcessedEventRepository;
import com.olp.progressservice.service.ProgressService;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

/** enrollment.created -> khởi tạo tiến độ khóa học. Idempotent theo eventId. */
@Component
public class EnrollmentEventsListener {

    private final ObjectMapper mapper;
    private final ProgressService progress;
    private final ProcessedEventRepository processed;
    private final Clock clock;

    public EnrollmentEventsListener(ObjectMapper mapper, ProgressService progress,
                                    ProcessedEventRepository processed, Clock clock) {
        this.mapper = mapper;
        this.progress = progress;
        this.processed = processed;
        this.clock = clock;
    }

    @KafkaListener(topics = "enrollment.created", groupId = "learning-progress-service")
    @Transactional
    public void onEnrollmentCreated(String payload) {
        EventEnvelope envelope = EventReader.envelope(mapper, payload);
        if (envelope.correlationId() != null) {
            MDC.put("correlationId", envelope.correlationId());
        }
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
            MDC.remove("correlationId");
        }
    }
}
