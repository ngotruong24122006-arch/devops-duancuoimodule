package com.olp.enrollmentservice.dto;

import com.olp.enrollmentservice.domain.Enrollment;
import com.olp.enrollmentservice.domain.EnrollmentStatus;

import java.time.Instant;

public record EnrollmentResponse(Long id, Long studentId, Long courseId, String courseTitle,
                                 EnrollmentStatus status, Instant enrolledAt, Instant cancelledAt,
                                 Instant completedAt) {

    public static EnrollmentResponse from(Enrollment e) {
        return new EnrollmentResponse(e.getId(), e.getStudentId(), e.getCourseId(), e.getCourseTitle(),
                e.getStatus(), e.getEnrolledAt(), e.getCancelledAt(), e.getCompletedAt());
    }
}
