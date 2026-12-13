package io.github.jacksonhua.lastjava.starter.web;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.jacksonhua.lastjava.common.exception.ErrorCodeResolver;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.context.annotation.Bean;

class LegacyWebAutoConfigurationTest {

    private final WebApplicationContextRunner contextRunner =
        new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(LegacyWebAutoConfiguration.class));

    @Test
    void standardModeIsEnabledByDefault() {
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(LegacyWebProperties.class);
            assertThat(context).hasSingleBean(ApiResponseBodyAdvice.class);
            assertThat(context).hasSingleBean(ApiExceptionHandler.class);
            assertThat(context).hasBean("legacyWebTraceIdFilterRegistration");
        });
    }

    @Test
    void fixed200ModeIsEnabled() {
        contextRunner
            .withPropertyValues("java-legacy.web.response.mode=FIXED_200")
            .run(context -> {
                assertThat(context).hasSingleBean(ApiResponseBodyAdvice.class);
                assertThat(context).hasSingleBean(ApiExceptionHandler.class);
                assertThat(context).hasBean("legacyWebTraceIdFilterRegistration");
            });
    }

    @Test
    void offModeRegistersNothing() {
        contextRunner
            .withPropertyValues("java-legacy.web.response.mode=OFF")
            .run(context -> {
                assertThat(context).doesNotHaveBean(ApiResponseBodyAdvice.class);
                assertThat(context).doesNotHaveBean(ApiExceptionHandler.class);
                assertThat(context).doesNotHaveBean("legacyWebTraceIdFilterRegistration");
            });
    }

    @Test
    void userDefinedAdviceAndHandlerBackOffAutoConfiguration() {
        contextRunner
            .withUserConfiguration(CustomIntegrationConfiguration.class)
            .run(context -> {
                assertThat(context).hasSingleBean(ApiResponseBodyAdvice.class);
                assertThat(context.getBean(ApiResponseBodyAdvice.class))
                    .isInstanceOf(CustomApiResponseBodyAdvice.class);
                assertThat(context).hasSingleBean(ApiExceptionHandler.class);
                assertThat(context.getBean(ApiExceptionHandler.class))
                    .isInstanceOf(CustomApiExceptionHandler.class);
            });
    }

    static class CustomIntegrationConfiguration {

        @Bean
        ApiResponseBodyAdvice customApiResponseBodyAdvice(LegacyWebProperties properties) {
            return new CustomApiResponseBodyAdvice(properties);
        }

        @Bean
        ApiExceptionHandler customApiExceptionHandler(
            LegacyWebProperties properties,
            ObjectProvider<ErrorCodeResolver> resolvers
        ) {
            return new CustomApiExceptionHandler(properties, resolvers);
        }
    }

    static class CustomApiResponseBodyAdvice extends ApiResponseBodyAdvice {

        CustomApiResponseBodyAdvice(LegacyWebProperties properties) {
            super(properties);
        }
    }

    static class CustomApiExceptionHandler extends ApiExceptionHandler {

        CustomApiExceptionHandler(
            LegacyWebProperties properties,
            ObjectProvider<ErrorCodeResolver> resolvers
        ) {
            super(properties, resolvers);
        }
    }
}
