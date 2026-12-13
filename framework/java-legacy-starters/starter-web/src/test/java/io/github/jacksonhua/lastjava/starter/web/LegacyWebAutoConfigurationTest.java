package io.github.jacksonhua.lastjava.starter.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;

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
}
