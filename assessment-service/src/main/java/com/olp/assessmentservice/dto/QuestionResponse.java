package com.olp.assessmentservice.dto;

import com.olp.assessmentservice.domain.QuestionType;

import java.util.List;

/** correct = null khi trả cho học viên để không lộ đáp án. */
public record QuestionResponse(Long id, String text, QuestionType type, int points, int position,
                               List<OptionResponse> options) {

    public record OptionResponse(Long id, String text, Boolean correct) {
    }
}
