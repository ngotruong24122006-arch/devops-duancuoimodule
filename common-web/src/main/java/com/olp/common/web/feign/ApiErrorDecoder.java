package com.olp.common.web.feign;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.olp.common.web.exception.DownstreamClientException;
import com.olp.common.web.exception.DownstreamUnavailableException;
import feign.Response;
import feign.codec.ErrorDecoder;
import org.springframework.http.HttpStatus;

import java.io.IOException;
import java.io.InputStream;

/**
 * Dịch lỗi HTTP của service được gọi thành exception của hệ thống:
 * 4xx -> DownstreamClientException (giữ nguyên status + code + message),
 * 5xx và 401 (secret nội bộ sai) -> DownstreamUnavailableException (503).
 */
public class ApiErrorDecoder implements ErrorDecoder {

    private final ObjectMapper mapper;

    public ApiErrorDecoder(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public Exception decode(String methodKey, Response response) {
        int status = response.status();
        if (status == 401 || status >= 500) {
            return new DownstreamUnavailableException("Dịch vụ phụ thuộc tạm thời không khả dụng");
        }
        HttpStatus http = HttpStatus.resolve(status);
        if (http == null) {
            return new DownstreamUnavailableException("Dịch vụ phụ thuộc trả về mã không hợp lệ");
        }
        String code = http.name();
        String message = http.getReasonPhrase();
        if (response.body() != null) {
            try (InputStream in = response.body().asInputStream()) {
                JsonNode root = mapper.readTree(in);
                JsonNode error = root == null ? null : root.get("error");
                if (error != null) {
                    if (error.hasNonNull("code")) {
                        code = error.get("code").asText();
                    }
                    if (error.hasNonNull("message")) {
                        message = error.get("message").asText();
                    }
                }
            } catch (IOException | RuntimeException ignored) {
                // thân phản hồi không phải JSON chuẩn: dùng mô tả mặc định
            }
        }
        return new DownstreamClientException(http, code, message);
    }
}
