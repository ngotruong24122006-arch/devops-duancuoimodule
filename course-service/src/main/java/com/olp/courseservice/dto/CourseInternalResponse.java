package com.olp.courseservice.dto;

import com.olp.courseservice.domain.CourseStatus;

/** Dùng cho service khác (enrollment, progress, assessment). */
public record CourseInternalResponse(Long id, String title, Long instructorId, CourseStatus status,
                                     long totalLessons) {
}
