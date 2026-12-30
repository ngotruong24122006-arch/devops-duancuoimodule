package com.olp.common.web.logging;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.olp.common.web.correlation.CorrelationId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BusinessOperationLoggingAspectTest {

    private final Logger logger = (Logger) LoggerFactory.getLogger(BusinessOperationLoggingAspect.class);
    private final ListAppender<ILoggingEvent> appender = new ListAppender<>();

    @BeforeEach
    void attachAppender() {
        logger.addAppender(appender);
        appender.start();
        MDC.put(CorrelationId.MDC_KEY, "trace-123");
    }

    @AfterEach
    void detachAppender() {
        MDC.clear();
        logger.detachAppender(appender);
        appender.stop();
    }

    @Test
    void logsSuccessfulServiceOperationWithTraceId() {
        DemoService service = serviceProxy();

        assertThat(service.run()).isEqualTo("ok");

        assertThat(appender.list).singleElement()
                .extracting(ILoggingEvent::getFormattedMessage)
                .asString()
                .contains("DemoService.run", "traceId=trace-123");
    }

    @Test
    void logsFailureAndPropagatesOriginalException() {
        DemoService service = serviceProxy();

        assertThatThrownBy(service::fail).isInstanceOf(IllegalStateException.class);

        assertThat(appender.list).singleElement()
                .extracting(ILoggingEvent::getFormattedMessage)
                .asString()
                .contains("DemoService.fail", "errorType=IllegalStateException", "traceId=trace-123");
    }

    @Test
    void generatesTraceIdWhenNoRequestContextExistsAndClearsItAfterward() {
        MDC.clear();

        serviceProxy().run();

        assertThat(appender.list).singleElement()
                .extracting(ILoggingEvent::getFormattedMessage)
                .asString()
                .matches(".*traceId=[0-9a-f-]{36}$");
        assertThat(CorrelationId.current()).isNull();
    }

    @Test
    void makesGeneratedTraceIdAvailableInsideBusinessOperation() {
        MDC.clear();

        String traceId = serviceProxy().currentTraceId();

        assertThat(traceId).matches("[0-9a-f-]{36}");
        assertThat(CorrelationId.current()).isNull();
    }

    @Test
    void tracesScheduledServiceOperations() {
        MDC.clear();
        ScheduledOperation operation = scheduledOperationProxy();

        operation.run();

        assertThat(appender.list).singleElement()
                .extracting(ILoggingEvent::getFormattedMessage)
                .asString()
                .contains("ScheduledOperation.run")
                .matches(".*traceId=[0-9a-f-]{36}$");
        assertThat(CorrelationId.current()).isNull();
    }

    private DemoService serviceProxy() {
        AspectJProxyFactory factory = new AspectJProxyFactory(new DemoService());
        factory.addAspect(new BusinessOperationLoggingAspect());
        return factory.getProxy();
    }

    private ScheduledOperation scheduledOperationProxy() {
        AspectJProxyFactory factory = new AspectJProxyFactory(new ScheduledOperation());
        factory.addAspect(new BusinessOperationLoggingAspect());
        return factory.getProxy();
    }

    @Service
    public static class ScheduledOperation {

        @Scheduled(fixedDelay = 1)
        public void run() {
        }
    }

    @Service
    public static class DemoService {

        public String run() {
            return "ok";
        }

        public String currentTraceId() {
            return CorrelationId.current();
        }

        public void fail() {
            throw new IllegalStateException();
        }
    }
}
