package com.olp.courseservice.dto;

import com.olp.courseservice.domain.Material;

public record MaterialResponse(Long id, Long lessonId, String name, String url) {

    public static MaterialResponse from(Material m) {
        return new MaterialResponse(m.getId(), m.getLessonId(), m.getName(), m.getUrl());
    }
}
