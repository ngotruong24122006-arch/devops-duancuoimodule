package com.olp.common.web.feign;

import com.olp.common.web.correlation.CorrelationId;
import com.olp.common.web.security.AuthenticatedUser;
import com.olp.common.web.security.SecurityHeaders;
import feign.RequestInterceptor;
import feign.RequestTemplate;

import java.util.stream.Collectors;

/**
 * Khi service gọi service khác qua Feign: truyền correlation id, secret nội bộ và danh tính hiện tại.
 * Nếu không có người dùng (job nền, consumer Kafka) thì gọi bằng danh tính hệ thống (role SERVICE).
 */
public class FeignHeaderPropagationInterceptor implements RequestInterceptor {

    private final String internalSecret;

    public FeignHeaderPropagationInterceptor(String internalSecret) {
        this.internalSecret = internalSecret;
    }

    @Override
    public void apply(RequestTemplate template) {
        String correlationId = CorrelationId.current();
        if (correlationId != null) {
            template.header(CorrelationId.HEADER, correlationId);
        }
        template.header(SecurityHeaders.INTERNAL_SECRET, internalSecret);
        AuthenticatedUser user = AuthenticatedUser.currentOptional().orElse(null);
        if (user != null) {
            template.header(SecurityHeaders.USER_ID, String.valueOf(user.id()));
            if (user.username() != null) {
                template.header(SecurityHeaders.USERNAME, user.username());
            }
            template.header(SecurityHeaders.ROLES, user.roles().stream().collect(Collectors.joining(",")));
        } else {
            template.header(SecurityHeaders.USER_ID, "0");
            template.header(SecurityHeaders.USERNAME, "system");
            template.header(SecurityHeaders.ROLES, "SERVICE");
        }
    }
}
