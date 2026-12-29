package com.olp.assessmentservice.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record AssessmentRequest(@NotNull @Positive Long courseId,
                                @NotBlank @Size(max = 200) String title,
                                @Size(max = 2000) String description,
                                @NotNull @Min(1) @Max(480) Integer durationMinutes,
                                @NotNull @Min(1) @Max(20) Integer maxAttempts,
                                @NotNull @Min(1) @Max(100) Integer passingPercent) {
}
