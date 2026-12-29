package com.olp.courseservice.dto;

import com.olp.courseservice.domain.Lesson;
import com.olp.courseservice.domain.LessonType;

public record LessonResponse(Long id, Long sectionId, Long courseId, String title, LessonType type, String content,
                             String videoUrl, int durationMinutes, int position, boolean preview) {

    public static LessonResponse from(Lesson l) {
        return new LessonResponse(l.getId(), l.getSectionId(), l.getCourseId(), l.getTitle(), l.getType(),
                l.getContent(), l.getVideoUrl(), l.getDurationMinutes(), l.getPosition(), l.isPreview());
    }
}
