package com.olp.common.web.correlation;

import org.slf4j.MDC;

public final class CorrelationId {

    public static final String HEADER = "X-Correlation-Id";
    public static final String MDC_KEY = "correlationId";
    public static final String TRACE_ID_MDC_KEY = "traceId";

    private CorrelationId() {
    }

    /** Correlation id của request hiện tại (null nếu không có). */
    public static String current() {
        return MDC.get(MDC_KEY);
    }

    public static void set(String id) {
        MDC.put(MDC_KEY, id);
        MDC.put(TRACE_ID_MDC_KEY, id);
    }

    public static void clear() {
        MDC.remove(MDC_KEY);
        MDC.remove(TRACE_ID_MDC_KEY);
    }
}
