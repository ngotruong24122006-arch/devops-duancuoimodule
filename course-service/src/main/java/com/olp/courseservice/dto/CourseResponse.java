package com.olp.courseservice.dto;

import com.olp.courseservice.domain.Course;
import com.olp.courseservice.domain.CourseStatus;

import java.time.Instant;

public record CourseResponse(Long id, String title, String description, Long instructorId, Long categoryId,
                             String categoryName, String thumbnailUrl, CourseStatus status, Instant createdAt,
                             Instant updatedAt, Instant publishedAt) {

    public static CourseResponse from(Course c, String categoryName) {
        return new CourseResponse(c.getId(), c.getTitle(), c.getDescription(), c.getInstructorId(),
                c.getCategoryId(), categoryName, c.getThumbnailUrl(), c.getStatus(), c.getCreatedAt(),
                c.getUpdatedAt(), c.getPublishedAt());
    }
}
