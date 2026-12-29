package com.olp.assessmentservice.dto;

public record AssessmentGradedEvent(Long attemptId, Long assessmentId, String assessmentTitle, Long courseId,
                                    Long studentId, int score, int maxScore, int percent, boolean passed) {
}
