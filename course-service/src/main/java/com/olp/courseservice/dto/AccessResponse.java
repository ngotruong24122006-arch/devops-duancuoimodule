package com.olp.courseservice.dto;

/** Phản hồi của enrollment-service khi kiểm tra quyền học. */
public record AccessResponse(boolean allowed) {
}
