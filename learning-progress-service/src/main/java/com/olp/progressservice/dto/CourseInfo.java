package com.olp.progressservice.dto;

public record CourseInfo(Long id, String title, Long instructorId, String status, long totalLessons) {
}
