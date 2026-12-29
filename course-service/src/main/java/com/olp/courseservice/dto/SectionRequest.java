package com.olp.courseservice.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SectionRequest(@NotBlank @Size(max = 200) String title, @Min(1) Integer position) {
}
