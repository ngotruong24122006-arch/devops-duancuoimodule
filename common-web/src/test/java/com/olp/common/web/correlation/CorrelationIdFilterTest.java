package com.olp.common.web.correlation;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class CorrelationIdFilterTest {

    private final CorrelationIdFilter filter = new CorrelationIdFilter();

    @Test
    void generatesIdWhenMissingAndClearsMdcAfterwards() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> seenInChain = new AtomicReference<>();
        AtomicReference<String> traceIdInChain = new AtomicReference<>();
        FilterChain chain = (req, res) -> {
            seenInChain.set(MDC.get(CorrelationId.MDC_KEY));
            traceIdInChain.set(MDC.get(CorrelationId.TRACE_ID_MDC_KEY));
        };

        filter.doFilter(new MockHttpServletRequest(), response, chain);

        assertThat(seenInChain.get()).isNotBlank();
        assertThat(traceIdInChain.get()).isEqualTo(seenInChain.get());
        assertThat(response.getHeader(CorrelationId.HEADER)).isEqualTo(seenInChain.get());
        assertThat(MDC.get(CorrelationId.MDC_KEY)).isNull();
        assertThat(MDC.get(CorrelationId.TRACE_ID_MDC_KEY)).isNull();
    }

    @Test
    void keepsValidIncomingId() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(CorrelationId.HEADER, "abc-123");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> {
        });

        assertThat(response.getHeader(CorrelationId.HEADER)).isEqualTo("abc-123");
    }

    @Test
    void replacesUnsafeIncomingId() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(CorrelationId.HEADER, "bad id\nINJECT");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> {
        });

        assertThat(response.getHeader(CorrelationId.HEADER)).doesNotContain("INJECT").hasSize(36);
    }
}
