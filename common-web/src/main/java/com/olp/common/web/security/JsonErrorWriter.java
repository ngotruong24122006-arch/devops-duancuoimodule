package com.olp.common.web.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.olp.common.web.api.ApiResponse;
import com.olp.common.web.api.ErrorResponse;
import com.olp.common.web.correlation.CorrelationId;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Ghi lỗi JSON cho các tầng nằm ngoài Spring MVC (filter chain). */
final class JsonErrorWriter {

    private JsonErrorWriter() {
    }

    static void write(ObjectMapper mapper, HttpServletRequest request, HttpServletResponse response,
                      HttpStatus status, String code, String message) throws IOException {
        ErrorResponse error = new ErrorResponse(code, message, status.value(), request.getRequestURI(), List.of(),
                CorrelationId.current());
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        mapper.writeValue(response.getWriter(), ApiResponse.failure(message, error));
    }
}
