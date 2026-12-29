package com.olp.enrollmentservice.dto;

/** Phần thông tin khóa học mà enrollment-service cần từ course-service. */
public record CourseInfo(Long id, String title, Long instructorId, String status, long totalLessons) {
}
