package com.olp.common.testsupport;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Annotation gộp cho integration test: tắt Config Server và Eureka, đặt secret nội bộ cho test.
 * Dùng cùng {@code @DynamicPropertySource} gọi {@link TestInfra#registerPostgres} (và Kafka/Redis nếu cần).
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@ActiveProfiles("test")
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "spring.cloud.config.import-check.enabled=false",
        "eureka.client.enabled=false",
        "spring.cloud.discovery.enabled=false",
        "olp.security.internal-secret=integration-test-secret"
})
public @interface IntegrationTest {
}
