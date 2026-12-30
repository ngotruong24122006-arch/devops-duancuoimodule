package com.olp.enrollmentservice.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.olp.common.web.correlation.CorrelationId;
import com.olp.common.web.event.EventEnvelope;
import com.olp.common.web.event.EventReader;
import com.olp.enrollmentservice.dto.CourseCompletedPayload;
import com.olp.enrollmentservice.processed.ProcessedEvent;
import com.olp.enrollmentservice.processed.ProcessedEventRepository;
import com.olp.enrollmentservice.service.EnrollmentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

/**
 * progress.course-completed -> đánh dấu ghi danh COMPLETED. Idempotent theo eventId.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ProgressEventsListener {

    private final ObjectMapper mapper;
    private final EnrollmentService enrollments;
    private final ProcessedEventRepository processed;
    private final Clock clock;

    @KafkaListener(topics = "progress.course-completed", groupId = "enrollment-service")
    @Transactional
    public void onCourseCompleted(String payload) {
        EventEnvelope envelope = EventReader.envelope(mapper, payload);
        CorrelationId.set(envelope.correlationId() != null ? envelope.correlationId() : envelope.eventId());
        try {
            if (processed.existsById(envelope.eventId())) {
                log.debug("Bỏ qua sự kiện trùng {}", envelope.eventId());
                return;
            }
            CourseCompletedPayload data = EventReader.data(mapper, envelope, CourseCompletedPayload.class);
            if (data.studentId() == null || data.courseId() == null) {
                throw new IllegalArgumentException("Thiếu studentId/courseId");
            }
            enrollments.markCompleted(data.studentId(), data.courseId());
            processed.save(new ProcessedEvent(envelope.eventId(), clock.instant()));
        } finally {
            CorrelationId.clear();
        }
    }
}
