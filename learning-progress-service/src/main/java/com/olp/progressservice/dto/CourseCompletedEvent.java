package com.olp.progressservice.dto;

public record CourseCompletedEvent(Long studentId, Long courseId, String courseTitle) {
}
