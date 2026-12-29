package com.olp.courseservice.dto;

import com.olp.courseservice.domain.LessonType;

import java.util.List;

/** Mục lục khóa học: không chứa nội dung bài học nên công khai được cho khóa PUBLISHED. */
public record CurriculumResponse(Long courseId, List<SectionItem> sections) {

    public record SectionItem(Long id, String title, int position, List<LessonItem> lessons) {
    }

    public record LessonItem(Long id, String title, LessonType type, int durationMinutes, int position,
                             boolean preview) {
    }
}
