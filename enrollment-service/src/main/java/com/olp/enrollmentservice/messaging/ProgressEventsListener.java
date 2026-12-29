package com.olp.enrollmentservice.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.olp.common.web.event.EventEnvelope;
import com.olp.common.web.event.EventReader;
import com.olp.enrollmentservice.dto.CourseCompletedPayload;
import com.olp.enrollmentservice.processed.ProcessedEvent;
import com.olp.enrollmentservice.processed.ProcessedEventRepository;
import com.olp.enrollmentservice.service.EnrollmentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

/** progress.course-completed -> đánh dấu ghi danh COMPLETED. Idempotent theo eventId. */
@Component
public class ProgressEventsListener {

    private static final Logger log = LoggerFactory.getLogger(ProgressEventsListener.class);

    private final ObjectMapper mapper;
    private final EnrollmentService enrollments;
    private final ProcessedEventRepository processed;
    private final Clock clock;

    public ProgressEventsListener(ObjectMapper mapper, EnrollmentService enrollments,
                                  ProcessedEventRepository processed, Clock clock) {
        this.mapper = mapper;
        this.enrollments = enrollments;
        this.processed = processed;
        this.clock = clock;
    }

    @KafkaListener(topics = "progress.course-completed", groupId = "enrollment-service")
    @Transactional
    public void onCourseCompleted(String payload) {
        EventEnvelope envelope = EventReader.envelope(mapper, payload);
        if (envelope.correlationId() != null) {
            MDC.put("correlationId", envelope.correlationId());
        }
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
            MDC.remove("correlationId");
        }
    }
}
