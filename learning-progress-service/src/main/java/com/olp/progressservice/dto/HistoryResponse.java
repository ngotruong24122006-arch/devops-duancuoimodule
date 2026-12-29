package com.olp.progressservice.dto;

import com.olp.progressservice.domain.HistoryAction;
import com.olp.progressservice.domain.LearningHistory;

import java.time.Instant;

public record HistoryResponse(Long id, Long courseId, Long lessonId, HistoryAction action, Instant occurredAt) {

    public static HistoryResponse from(LearningHistory h) {
        return new HistoryResponse(h.getId(), h.getCourseId(), h.getLessonId(), h.getAction(), h.getOccurredAt());
    }
}
