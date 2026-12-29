package com.olp.common.testsupport;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Container dùng chung (singleton) cho toàn bộ test trong một JVM: khởi động một lần, tắt khi JVM thoát
 * (Ryuk của Testcontainers dọn dẹp). Cần Docker daemon khi chạy integration test.
 */
public final class TestInfra {

    private static PostgreSQLContainer<?> postgres;
    private static KafkaContainer kafka;
    private static GenericContainer<?> redis;

    private TestInfra() {
    }

    public static synchronized PostgreSQLContainer<?> postgres() {
        if (postgres == null) {
            postgres = new PostgreSQLContainer<>("postgres:16-alpine");
            postgres.start();
        }
        return postgres;
    }

    public static synchronized KafkaContainer kafka() {
        if (kafka == null) {
            kafka = new KafkaContainer(DockerImageName.parse("apache/kafka:3.9.0"));
            kafka.start();
        }
        return kafka;
    }

    public static synchronized GenericContainer<?> redis() {
        if (redis == null) {
            redis = new GenericContainer<>(DockerImageName.parse("redis:7-alpine")).withExposedPorts(6379);
            redis.start();
        }
        return redis;
    }

    public static void registerPostgres(DynamicPropertyRegistry registry) {
        PostgreSQLContainer<?> container = postgres();
        registry.add("spring.datasource.url", container::getJdbcUrl);
        registry.add("spring.datasource.username", container::getUsername);
        registry.add("spring.datasource.password", container::getPassword);
    }

    public static void registerKafka(DynamicPropertyRegistry registry) {
        KafkaContainer container = kafka();
        registry.add("spring.kafka.bootstrap-servers", container::getBootstrapServers);
    }

    public static void registerRedis(DynamicPropertyRegistry registry) {
        GenericContainer<?> container = redis();
        registry.add("spring.data.redis.host", container::getHost);
        registry.add("spring.data.redis.port", () -> container.getMappedPort(6379));
        registry.add("spring.data.redis.password", () -> "");
    }
}
