package com.olp.progressservice.dto;

import com.olp.progressservice.domain.CourseProgress;

import java.time.Instant;
import java.util.List;

public record CourseProgressResponse(Long courseId, int totalLessons, int completedLessons, int percentComplete,
                                     boolean completed, Instant startedAt, Instant lastActivityAt,
                                     Instant completedAt, List<Long> completedLessonIds) {

    public static CourseProgressResponse from(CourseProgress p, List<Long> completedLessonIds) {
        return new CourseProgressResponse(p.getCourseId(), p.getTotalLessons(), p.getCompletedLessons(),
                p.getPercentComplete(), p.getCompletedAt() != null, p.getStartedAt(), p.getLastActivityAt(),
                p.getCompletedAt(), completedLessonIds);
    }
}
