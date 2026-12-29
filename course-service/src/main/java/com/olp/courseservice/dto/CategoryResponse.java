package com.olp.courseservice.dto;

import com.olp.courseservice.domain.Category;

public record CategoryResponse(Long id, String name, String description) {

    public static CategoryResponse from(Category c) {
        return new CategoryResponse(c.getId(), c.getName(), c.getDescription());
    }
}
