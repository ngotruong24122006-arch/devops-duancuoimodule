package com.olp.apigateway.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Mỗi service có một route /{service-id}/** -> lb://{service-id}, cắt tiền tố trước khi chuyển tiếp.
 * Ví dụ: /user-service/api/auth/login -> user-service:/api/auth/login
 */
@Configuration
public class GatewayRoutesConfig {

    private static final List<String> SERVICES = List.of(
            "user-service",
            "course-service",
            "enrollment-service",
            "learning-progress-service",
            "assessment-service",
            "notification-service"
    );

    @Bean
    public RouteLocator routes(RouteLocatorBuilder builder) {
        RouteLocatorBuilder.Builder routes = builder.routes();
        for (String service : SERVICES) {
            routes.route(service, r -> r
                    .path("/" + service + "/**")
                    .filters(f -> f.rewritePath("/" + service + "/(?<segment>.*)", "/${segment}"))
                    .uri("lb://" + service));
        }
        return routes.build();
    }
}
