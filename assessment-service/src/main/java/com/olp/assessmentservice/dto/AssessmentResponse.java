package com.olp.assessmentservice.dto;

import com.olp.assessmentservice.domain.Assessment;

public record AssessmentResponse(Long id, Long courseId, String title, String description, int durationMinutes,
                                 int maxAttempts, int passingPercent, boolean published, long questionCount) {

    public static AssessmentResponse from(Assessment a, long questionCount) {
        return new AssessmentResponse(a.getId(), a.getCourseId(), a.getTitle(), a.getDescription(),
                a.getDurationMinutes(), a.getMaxAttempts(), a.getPassingPercent(), a.isPublished(), questionCount);
    }
}
