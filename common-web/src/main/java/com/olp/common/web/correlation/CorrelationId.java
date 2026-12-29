package com.olp.common.web.correlation;

import org.slf4j.MDC;

public final class CorrelationId {

    public static final String HEADER = "X-Correlation-Id";
    public static final String MDC_KEY = "correlationId";

    private CorrelationId() {
    }

    /** Correlation id của request hiện tại (null nếu không có). */
    public static String current() {
        return MDC.get(MDC_KEY);
    }
}
