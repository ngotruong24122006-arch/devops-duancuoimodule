package com.olp.common.web.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.olp.common.web.correlation.CorrelationIdFilter;
import com.olp.common.web.exception.GlobalExceptionHandler;
import com.olp.common.web.feign.ApiErrorDecoder;
import com.olp.common.web.feign.FeignHeaderPropagationInterceptor;
import com.olp.common.web.logging.BusinessOperationLoggingAspect;
import com.olp.common.web.security.JsonAccessDeniedHandler;
import com.olp.common.web.security.JsonAuthenticationEntryPoint;
import com.olp.common.web.security.OlpSecurityProperties;
import feign.RequestInterceptor;
import feign.Retryer;
import feign.codec.ErrorDecoder;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

/** Tự động đăng ký các thành phần dùng chung cho service servlet. */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@EnableConfigurationProperties(OlpSecurityProperties.class)
public class CommonWebAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public BusinessOperationLoggingAspect businessOperationLoggingAspect() {
        return new BusinessOperationLoggingAspect();
    }

    @Bean
    @ConditionalOnMissingBean
    public FilterRegistrationBean<CorrelationIdFilter> correlationIdFilter() {
        FilterRegistrationBean<CorrelationIdFilter> registration = new FilterRegistrationBean<>(new CorrelationIdFilter());
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registration;
    }

    @Bean
    @ConditionalOnMissingBean(name = "globalExceptionHandler")
    public GlobalExceptionHandler globalExceptionHandler() {
        return new GlobalExceptionHandler();
    }

    @Bean
    @ConditionalOnMissingBean
    public JsonAuthenticationEntryPoint jsonAuthenticationEntryPoint(ObjectMapper mapper) {
        return new JsonAuthenticationEntryPoint(mapper);
    }

    @Bean
    @ConditionalOnMissingBean
    public JsonAccessDeniedHandler jsonAccessDeniedHandler(ObjectMapper mapper) {
        return new JsonAccessDeniedHandler(mapper);
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(RequestInterceptor.class)
    static class FeignConfiguration {

        @Bean
        @ConditionalOnMissingBean
        FeignHeaderPropagationInterceptor feignHeaderPropagationInterceptor(OlpSecurityProperties properties) {
            return new FeignHeaderPropagationInterceptor(properties.getInternalSecret());
        }

        @Bean
        @ConditionalOnMissingBean(ErrorDecoder.class)
        ErrorDecoder apiErrorDecoder(ObjectMapper mapper) {
            return new ApiErrorDecoder(mapper);
        }

        /** Retry ngắn cho lỗi mạng (RetryableException); lỗi 4xx/5xx đã được decoder dịch nên không retry. */
        @Bean
        @ConditionalOnMissingBean
        Retryer feignRetryer() {
            return new Retryer.Default(200, 1000, 3);
        }
    }
}
