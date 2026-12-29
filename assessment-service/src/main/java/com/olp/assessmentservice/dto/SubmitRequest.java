package com.olp.assessmentservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Set;

public record SubmitRequest(@NotNull @Size(max = 200) List<@Valid AnswerRequest> answers) {

    public record AnswerRequest(@NotNull Long questionId, @NotNull @Size(max = 10) Set<Long> optionIds) {
    }
}
