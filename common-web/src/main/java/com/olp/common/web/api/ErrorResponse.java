package com.olp.common.web.api;

import java.util.List;

/** Chi tiết lỗi trả về trong {@link ApiResponse#error()}. */
public record ErrorResponse(
        String code,
        String message,
        int status,
        String path,
        List<FieldViolation> violations,
        String correlationId) {

    public record FieldViolation(String field, String message) {
    }
}
