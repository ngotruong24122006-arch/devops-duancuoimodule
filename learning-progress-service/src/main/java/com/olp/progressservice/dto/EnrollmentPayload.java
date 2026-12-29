package com.olp.progressservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record EnrollmentPayload(Long enrollmentId, Long studentId, Long courseId, String courseTitle) {
}
