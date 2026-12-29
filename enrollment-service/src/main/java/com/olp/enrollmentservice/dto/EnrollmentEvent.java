package com.olp.enrollmentservice.dto;

public record EnrollmentEvent(Long enrollmentId, Long studentId, Long courseId, String courseTitle,
                              Long instructorId) {
}
