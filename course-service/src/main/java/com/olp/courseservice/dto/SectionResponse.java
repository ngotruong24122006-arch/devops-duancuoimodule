package com.olp.courseservice.dto;

import com.olp.courseservice.domain.Section;

public record SectionResponse(Long id, Long courseId, String title, int position) {

    public static SectionResponse from(Section s) {
        return new SectionResponse(s.getId(), s.getCourseId(), s.getTitle(), s.getPosition());
    }
}
