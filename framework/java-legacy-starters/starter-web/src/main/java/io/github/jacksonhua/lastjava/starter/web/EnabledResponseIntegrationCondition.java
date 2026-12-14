package io.github.jacksonhua.lastjava.starter.web;

import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.type.AnnotatedTypeMetadata;

final class EnabledResponseIntegrationCondition implements Condition {

    @Override
    public boolean matches(
        ConditionContext context,
        AnnotatedTypeMetadata metadata
    ) {
        String mode = context.getEnvironment().getProperty(
            "java-legacy.web.response.mode",
            "STANDARD"
        );
        return !"OFF".equalsIgnoreCase(mode);
    }
}
