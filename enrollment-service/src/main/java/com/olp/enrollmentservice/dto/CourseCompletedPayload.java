package com.olp.enrollmentservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CourseCompletedPayload(Long studentId, Long courseId) {
}
