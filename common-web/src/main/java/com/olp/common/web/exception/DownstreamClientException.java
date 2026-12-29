package com.olp.common.web.exception;

import org.springframework.http.HttpStatus;

/** Service khác trả lỗi 4xx (lỗi nghiệp vụ). Không được tính là lỗi hạ tầng cho circuit breaker. */
public class DownstreamClientException extends AppException {

    public DownstreamClientException(HttpStatus status, String code, String message) {
        super(status, code, message);
    }
}
