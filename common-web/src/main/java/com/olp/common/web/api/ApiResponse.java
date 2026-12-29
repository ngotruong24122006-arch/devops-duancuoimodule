package com.olp.common.web.api;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

/** Khuôn response thống nhất cho mọi service. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(
        boolean success,
        String message,
        T data,
        ErrorResponse error,
        Instant timestamp) {

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, "OK", data, null, Instant.now());
    }

    public static <T> ApiResponse<T> ok(T data, String message) {
        return new ApiResponse<>(true, message, data, null, Instant.now());
    }

    public static <T> ApiResponse<T> created(T data) {
        return new ApiResponse<>(true, "Created", data, null, Instant.now());
    }

    public static ApiResponse<Void> noData(String message) {
        return new ApiResponse<>(true, message, null, null, Instant.now());
    }

    public static ApiResponse<Void> failure(String message, ErrorResponse error) {
        return new ApiResponse<>(false, message, null, error, Instant.now());
    }
}
