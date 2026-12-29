package com.olp.courseservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CourseRequest(@NotBlank @Size(max = 200) String title,
                            @Size(max = 10000) String description,
                            Long categoryId,
                            @Size(max = 500) String thumbnailUrl) {
}
