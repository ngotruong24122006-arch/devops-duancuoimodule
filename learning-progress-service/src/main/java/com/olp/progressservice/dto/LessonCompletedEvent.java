package com.olp.progressservice.dto;

public record LessonCompletedEvent(Long studentId, Long courseId, Long lessonId, int percentComplete) {
}
