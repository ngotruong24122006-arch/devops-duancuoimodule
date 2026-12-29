package com.olp.assessmentservice.dto;

import com.olp.assessmentservice.domain.Attempt;
import com.olp.assessmentservice.domain.AttemptStatus;

import java.time.Instant;
import java.util.List;

public record AttemptResponse(Long id, Long assessmentId, Long studentId, int attemptNo, AttemptStatus status,
                              Instant startedAt, Instant deadlineAt, Instant submittedAt, int score, int maxScore,
                              int percent, boolean passed, List<QuestionResponse> questions,
                              List<AnswerResult> answers) {

    public record AnswerResult(Long questionId, boolean correct, int pointsAwarded) {
    }

    public static AttemptResponse from(Attempt a, List<QuestionResponse> questions, List<AnswerResult> answers) {
        return new AttemptResponse(a.getId(), a.getAssessmentId(), a.getStudentId(), a.getAttemptNo(),
                a.getStatus(), a.getStartedAt(), a.getDeadlineAt(), a.getSubmittedAt(), a.getScore(),
                a.getMaxScore(), a.getPercent(), a.isPassed(), questions, answers);
    }
}
