package com.olp.courseservice.dto;

public record CoursePublishedEvent(Long courseId, String title, Long instructorId) {
}
