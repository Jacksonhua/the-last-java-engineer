package io.github.jacksonhua.lastjava.starter.web;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;

@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnEnabledResponseIntegration
@EnableConfigurationProperties(LegacyWebProperties.class)
public class LegacyWebAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public ApiResponseBodyAdvice apiResponseBodyAdvice(LegacyWebProperties properties) {
        return new ApiResponseBodyAdvice(properties);
    }

    @Bean
    @ConditionalOnMissingBean
    public ApiExceptionHandler apiExceptionHandler(
        LegacyWebProperties properties,
        org.springframework.beans.factory.ObjectProvider<
            io.github.jacksonhua.lastjava.common.exception.ErrorCodeResolver
        > resolvers
    ) {
        return new ApiExceptionHandler(properties, resolvers);
    }

    @Bean(name = "legacyWebTraceIdFilterRegistration")
    @ConditionalOnMissingBean(name = "legacyWebTraceIdFilterRegistration")
    public FilterRegistrationBean<TraceIdFilter> traceIdFilter(LegacyWebProperties properties) {
        FilterRegistrationBean<TraceIdFilter> registration =
            new FilterRegistrationBean<TraceIdFilter>(new TraceIdFilter(properties));
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
        return registration;
    }
}
