package com.olp.courseservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record MaterialRequest(@NotBlank @Size(max = 200) String name,
                              @NotBlank @Size(max = 500)
                              @Pattern(regexp = "^https?://.+", message = "phải là URL http(s)") String url) {
}
