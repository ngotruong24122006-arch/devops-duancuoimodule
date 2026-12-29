package com.olp.assessmentservice.dto;

import java.util.List;

public record AssessmentDetailResponse(AssessmentResponse assessment, List<QuestionResponse> questions) {
}
