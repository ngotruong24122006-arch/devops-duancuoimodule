package com.olp.assessmentservice.dto;

public record CourseInfo(Long id, String title, Long instructorId, String status, long totalLessons) {
}
