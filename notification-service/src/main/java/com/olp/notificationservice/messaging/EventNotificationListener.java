package com.olp.notificationservice.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.olp.common.web.event.EventEnvelope;
import com.olp.common.web.event.EventReader;
import com.olp.notificationservice.domain.NotificationType;
import com.olp.notificationservice.service.NotificationService;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Chuyển sự kiện nghiệp vụ thành thông báo. Chống trùng nhờ UNIQUE (event_id, user_id) trong NotificationService,
 * nên giao lại cùng một sự kiện không tạo thêm thông báo.
 */
@Component
public class EventNotificationListener {

    private static final String GROUP = "notification-service";

    private final ObjectMapper mapper;
    private final NotificationService notifications;

    public EventNotificationListener(ObjectMapper mapper, NotificationService notifications) {
        this.mapper = mapper;
        this.notifications = notifications;
    }

    @KafkaListener(topics = "enrollment.created", groupId = GROUP)
    public void onEnrollmentCreated(String payload) {
        handle(payload, (env, d) -> {
            Long studentId = requireLong(d, "studentId");
            String title = text(d, "courseTitle");
            Long courseId = d.path("courseId").asLong();
            notifications.create(env.eventId(), studentId, NotificationType.ENROLLMENT_CREATED,
                    "Đăng ký khóa học thành công", "Bạn đã ghi danh khóa học \"" + title + "\". Chúc bạn học tốt!",
                    courseId, true);
            if (d.hasNonNull("instructorId")) {
                notifications.create(env.eventId(), d.get("instructorId").asLong(), NotificationType.NEW_STUDENT,
                        "Có học viên mới", "Một học viên vừa ghi danh khóa học \"" + title + "\".", courseId, false);
            }
        });
    }

    @KafkaListener(topics = "enrollment.cancelled", groupId = GROUP)
    public void onEnrollmentCancelled(String payload) {
        handle(payload, (env, d) -> notifications.create(env.eventId(), requireLong(d, "studentId"),
                NotificationType.ENROLLMENT_CANCELLED, "Đã hủy ghi danh",
                "Bạn đã hủy ghi danh khóa học \"" + text(d, "courseTitle") + "\".", d.path("courseId").asLong(),
                false));
    }

    @KafkaListener(topics = "course.published", groupId = GROUP)
    public void onCoursePublished(String payload) {
        handle(payload, (env, d) -> notifications.create(env.eventId(), requireLong(d, "instructorId"),
                NotificationType.COURSE_PUBLISHED, "Khóa học đã được xuất bản",
                "Khóa học \"" + text(d, "title") + "\" của bạn đã được xuất bản.", d.path("courseId").asLong(),
                true));
    }

    @KafkaListener(topics = "progress.course-completed", groupId = GROUP)
    public void onCourseCompleted(String payload) {
        handle(payload, (env, d) -> notifications.create(env.eventId(), requireLong(d, "studentId"),
                NotificationType.COURSE_COMPLETED, "Chúc mừng bạn đã hoàn thành khóa học",
                "Bạn đã hoàn thành khóa học \"" + text(d, "courseTitle") + "\".", d.path("courseId").asLong(), true));
    }

    @KafkaListener(topics = "assessment.graded", groupId = GROUP)
    public void onAssessmentGraded(String payload) {
        handle(payload, (env, d) -> {
            boolean passed = d.path("passed").asBoolean();
            notifications.create(env.eventId(), requireLong(d, "studentId"), NotificationType.ASSESSMENT_GRADED,
                    "Kết quả bài kiểm tra",
                    "Bài \"" + text(d, "assessmentTitle") + "\": " + d.path("score").asInt() + "/"
                            + d.path("maxScore").asInt() + " điểm (" + d.path("percent").asInt() + "%) - "
                            + (passed ? "ĐẠT" : "CHƯA ĐẠT") + ".", d.path("courseId").asLong(), true);
        });
    }

    private void handle(String payload, Handler handler) {
        EventEnvelope envelope = EventReader.envelope(mapper, payload);
        if (envelope.correlationId() != null) {
            MDC.put("correlationId", envelope.correlationId());
        }
        try {
            handler.accept(envelope, envelope.data());
        } finally {
            MDC.remove("correlationId");
        }
    }

    private static Long requireLong(JsonNode node, String field) {
        if (!node.hasNonNull(field) || !node.get(field).canConvertToLong()) {
            throw new IllegalArgumentException("Thiếu trường " + field);
        }
        return node.get(field).asLong();
    }

    private static String text(JsonNode node, String field) {
        return node.path(field).asText("");
    }

    @FunctionalInterface
    private interface Handler {
        void accept(EventEnvelope envelope, JsonNode data);
    }
}
