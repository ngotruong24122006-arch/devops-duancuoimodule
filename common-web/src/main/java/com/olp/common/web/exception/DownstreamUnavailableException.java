package com.olp.common.web.exception;

import org.springframework.http.HttpStatus;

/** Service khác lỗi 5xx / không phản hồi. Trả 503 cho client, được tính là lỗi cho circuit breaker. */
public class DownstreamUnavailableException extends AppException {

    public DownstreamUnavailableException(String message) {
        super(HttpStatus.SERVICE_UNAVAILABLE, "SERVICE_UNAVAILABLE", message);
    }
}
