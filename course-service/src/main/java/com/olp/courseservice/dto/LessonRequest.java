package com.olp.courseservice.dto;

import com.olp.courseservice.domain.LessonType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record LessonRequest(@NotBlank @Size(max = 200) String title,
                            @NotNull LessonType type,
                            @Size(max = 50000) String content,
                            @Size(max = 500) String videoUrl,
                            @Min(0) @Max(1440) Integer durationMinutes,
                            @Min(1) Integer position,
                            Boolean preview) {
}
