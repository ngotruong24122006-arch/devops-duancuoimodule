package com.olp.assessmentservice.dto;

import com.olp.assessmentservice.domain.QuestionType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record QuestionRequest(@NotBlank @Size(max = 2000) String text,
                              @NotNull QuestionType type,
                              @NotNull @Min(1) @Max(100) Integer points,
                              @Min(1) Integer position,
                              @NotEmpty @Size(min = 2, max = 10) List<@Valid OptionRequest> options) {

    public record OptionRequest(@NotBlank @Size(max = 1000) String text, boolean correct) {
    }
}
