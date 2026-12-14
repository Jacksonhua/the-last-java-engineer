# Phase 1 Starter Web Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add `starter-web` with configurable response wrapping, API exception conversion, TraceId propagation, and STANDARD/FIXED_200/OFF modes.

**Architecture:** A Spring Boot 2.7 auto-configuration registers a TraceId filter, a ResponseBodyAdvice for ordinary JSON success bodies, and a RestControllerAdvice for API exceptions. Both read one `LegacyWebProperties` object and remain inactive when `java-legacy.web.response.mode=OFF`.

**Tech Stack:** Java 8, Spring Boot 2.7.18, Spring MVC 5.3, JUnit 5, AssertJ, MockMvc.

## Global Constraints

- Java 8 and Spring Boot `2.7.18` remain the fixed baseline.
- `starter-web` is a first-class Maven module in `java-legacy-starters`.
- The public configuration prefix is `java-legacy.web`.
- Response mode key is exactly `java-legacy.web.response.mode`.
- Allowed mode values are exactly `STANDARD`, `FIXED_200`, and `OFF`.
- Default mode is `STANDARD`.
- Success defaults are code `0` and message `请求成功`.
- `OFF` registers no response advice, no exception handler, and no TraceId filter.
- Success wrapping uses `ResponseBodyAdvice`; exception conversion uses `@RestControllerAdvice`.
- No Filter/AOP implementation switch is introduced.
- `ApiResponse`, `ResponseEntity`, binary, resource, streaming, `void`, and `@SkipApiResponse` success responses are passed through.
- `@SkipApiResponse` does not disable error conversion.
- TraceId prefers existing MDC, then an explicitly trusted request header, then a server-generated ID.
- Client trace headers are untrusted by default.
- TraceId is shared by response body, response header, and MDC; MDC is restored after request completion.
- Raw exception messages and stack traces are never returned to clients.
- No authentication, metrics, or tracing-provider integration is added.

### Task 1: Implement Starter Web

**Files:**
- Modify: `framework/pom.xml`
- Modify: `framework/java-legacy-dependencies/pom.xml`
- Modify: `scripts/verify-maven-model.ps1`
- Modify: `docs/CONTRACTS.md`
- Modify: `TODO.md`
- Modify: `progress/data/progress.json`
- Create: `framework/java-legacy-starters/pom.xml`
- Create: `framework/java-legacy-starters/starter-web/pom.xml`
- Create: `framework/java-legacy-starters/starter-web/README.md`
- Create: `framework/java-legacy-starters/starter-web/src/main/java/io/github/jacksonhua/lastjava/starter/web/LegacyWebProperties.java`
- Create: `framework/java-legacy-starters/starter-web/src/main/java/io/github/jacksonhua/lastjava/starter/web/ResponseMode.java`
- Create: `framework/java-legacy-starters/starter-web/src/main/java/io/github/jacksonhua/lastjava/starter/web/TraceContext.java`
- Create: `framework/java-legacy-starters/starter-web/src/main/java/io/github/jacksonhua/lastjava/starter/web/TraceIdFilter.java`
- Create: `framework/java-legacy-starters/starter-web/src/main/java/io/github/jacksonhua/lastjava/starter/web/ApiResponseBodyAdvice.java`
- Create: `framework/java-legacy-starters/starter-web/src/main/java/io/github/jacksonhua/lastjava/starter/web/ApiExceptionHandler.java`
- Create: `framework/java-legacy-starters/starter-web/src/main/java/io/github/jacksonhua/lastjava/starter/web/LegacyWebAutoConfiguration.java`
- Create: `framework/java-legacy-starters/starter-web/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`
- Create: `framework/java-legacy-starters/starter-web/src/test/java/io/github/jacksonhua/lastjava/starter/web/LegacyWebAutoConfigurationTest.java`
- Create: `framework/java-legacy-starters/starter-web/src/test/java/io/github/jacksonhua/lastjava/starter/web/support/TestApplication.java`
- Create: `framework/java-legacy-starters/starter-web/src/test/java/io/github/jacksonhua/lastjava/starter/web/support/TestController.java`
- Create: `framework/java-legacy-starters/starter-web/src/test/java/io/github/jacksonhua/lastjava/starter/web/StandardModeIntegrationTest.java`
- Create: `framework/java-legacy-starters/starter-web/src/test/java/io/github/jacksonhua/lastjava/starter/web/Fixed200ModeIntegrationTest.java`
- Create: `framework/java-legacy-starters/starter-web/src/test/java/io/github/jacksonhua/lastjava/starter/web/TrustedTraceHeaderIntegrationTest.java`
- Create: `framework/java-legacy-starters/starter-web/src/test/java/io/github/jacksonhua/lastjava/starter/web/ConfiguredResponseIntegrationTest.java`

**Interfaces:**
- Consumes: `common-exception`, `common-web`, Spring Boot 2.7 auto-configuration.
- Produces: `ResponseMode` enum with `STANDARD`, `FIXED_200`, `OFF`.
- Produces: `LegacyWebProperties` bound to `java-legacy.web`.
- Produces: auto-configured TraceId Filter, `ApiResponseBodyAdvice`, and `ApiExceptionHandler`.

- [ ] **Step 1: Write auto-configuration tests first**

Create `LegacyWebAutoConfigurationTest.java`:

```java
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
```

- [ ] **Step 2: Create test application and controller**

Create `TestApplication.java`:

```java
package io.github.jacksonhua.lastjava.starter.web.support;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;

@SpringBootConfiguration
@EnableAutoConfiguration
public class TestApplication {
}
```

Create `TestController.java`:

```java
package io.github.jacksonhua.lastjava.starter.web.support;

import io.github.jacksonhua.lastjava.common.exception.ApiException;
import io.github.jacksonhua.lastjava.common.exception.ErrorCode;
import io.github.jacksonhua.lastjava.common.web.ApiResponse;
import io.github.jacksonhua.lastjava.common.web.SkipApiResponse;
import java.util.Collections;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/test")
public class TestController {

    private enum TestError implements ErrorCode {
        ORDER_NOT_FOUND(40401, "order not found");

        private final int code;
        private final String message;

        TestError(int code, String message) {
            this.code = code;
            this.message = message;
        }

        @Override
        public int getCode() {
            return code;
        }

        @Override
        public String getMessage() {
            return message;
        }
    }

    @GetMapping("/ok")
    public Map<String, String> ok() {
        return Collections.singletonMap("value", "ok");
    }

    @SkipApiResponse
    @GetMapping("/raw")
    public Map<String, String> raw() {
        return Collections.singletonMap("value", "raw");
    }

    @GetMapping("/response")
    public ApiResponse<Map<String, String>> response() {
        return ApiResponse.success(Collections.singletonMap("value", "response"), "explicit-trace");
    }

    @GetMapping("/error")
    public Map<String, String> error() {
        throw new ApiException(TestError.ORDER_NOT_FOUND, 404);
    }

    @SkipApiResponse
    @GetMapping("/skip-error")
    public Map<String, String> skipError() {
        throw new ApiException(TestError.ORDER_NOT_FOUND, 404);
    }

    @GetMapping("/excluded")
    public Map<String, String> excluded() {
        return Collections.singletonMap("value", "excluded");
    }

    @GetMapping("/mapped")
    public Map<String, String> mapped() {
        throw new IllegalArgumentException("internal detail must not leak");
    }

    @GetMapping("/required")
    public Map<String, String> required(@RequestParam String value) {
        return Collections.singletonMap("value", value);
    }
}
```

- [ ] **Step 3: Run RED**

Run:

```powershell
.\mvnw.cmd -B -pl framework/java-legacy-starters/starter-web -am test
```

Expected: FAIL because `starter-web` and production classes do not exist.

- [ ] **Step 4: Create Starter module POMs**

Create `framework/java-legacy-starters/pom.xml`:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>io.github.jacksonhua</groupId>
        <artifactId>java-legacy-parent</artifactId>
        <version>0.1.0-SNAPSHOT</version>
        <relativePath>../java-legacy-parent/pom.xml</relativePath>
    </parent>

    <artifactId>java-legacy-starters</artifactId>
    <packaging>pom</packaging>

    <name>Java Legacy Starters</name>

    <modules>
        <module>starter-web</module>
    </modules>
</project>
```

Create `framework/java-legacy-starters/starter-web/pom.xml`:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>io.github.jacksonhua</groupId>
        <artifactId>java-legacy-parent</artifactId>
        <version>0.1.0-SNAPSHOT</version>
        <relativePath>../../java-legacy-parent/pom.xml</relativePath>
    </parent>

    <artifactId>starter-web</artifactId>
    <packaging>jar</packaging>

    <name>Java Legacy Starter Web</name>

    <dependencies>
        <dependency>
            <groupId>io.github.jacksonhua</groupId>
            <artifactId>common-exception</artifactId>
        </dependency>
        <dependency>
            <groupId>io.github.jacksonhua</groupId>
            <artifactId>common-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-configuration-processor</artifactId>
            <optional>true</optional>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>
</project>
```

Add `<module>java-legacy-starters</module>` to `framework/pom.xml`.

- [ ] **Step 5: Implement properties and mode**

Create `ResponseMode.java`:

```java
package io.github.jacksonhua.lastjava.starter.web;

public enum ResponseMode {
    STANDARD,
    FIXED_200,
    OFF
}
```

Create `LegacyWebProperties.java`:

```java
package io.github.jacksonhua.lastjava.starter.web;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "java-legacy.web")
public class LegacyWebProperties {

    private final Response response = new Response();
    private final Trace trace = new Trace();
    private final Error error = new Error();

    public Response getResponse() {
        return response;
    }

    public Trace getTrace() {
        return trace;
    }

    public Error getError() {
        return error;
    }

    public static class Response {
        private ResponseMode mode = ResponseMode.STANDARD;
        private int successCode = 0;
        private String successMessage = "\u8BF7\u6C42\u6210\u529F";
        private List<String> excludePaths = new ArrayList<String>();

        public ResponseMode getMode() {
            return mode;
        }

        public void setMode(ResponseMode mode) {
            this.mode = mode;
        }

        public int getSuccessCode() {
            return successCode;
        }

        public void setSuccessCode(int successCode) {
            this.successCode = successCode;
        }

        public String getSuccessMessage() {
            return successMessage;
        }

        public void setSuccessMessage(String successMessage) {
            this.successMessage = successMessage;
        }

        public List<String> getExcludePaths() {
            return excludePaths;
        }

        public void setExcludePaths(List<String> excludePaths) {
            this.excludePaths = excludePaths;
        }
    }

    public static class Trace {
        private String headerName = "X-Request-Id";
        private boolean trustIncomingHeader = false;

        public String getHeaderName() {
            return headerName;
        }

        public void setHeaderName(String headerName) {
            this.headerName = headerName;
        }

        public boolean isTrustIncomingHeader() {
            return trustIncomingHeader;
        }

        public void setTrustIncomingHeader(boolean trustIncomingHeader) {
            this.trustIncomingHeader = trustIncomingHeader;
        }
    }

    public static class Error {
        private Map<Integer, String> messages = new LinkedHashMap<Integer, String>();

        public Error() {
            messages.put(400, "\u8BF7\u6C42\u53C2\u6570\u9519\u8BEF");
            messages.put(401, "\u672A\u8BA4\u8BC1");
            messages.put(403, "\u65E0\u8BBF\u95EE\u6743\u9650");
            messages.put(404, "\u8D44\u6E90\u4E0D\u5B58\u5728");
            messages.put(405, "\u8BF7\u6C42\u65B9\u6CD5\u4E0D\u652F\u6301");
            messages.put(415, "\u4E0D\u652F\u6301\u7684\u5A92\u4F53\u7C7B\u578B");
            messages.put(500, "\u7CFB\u7EDF\u5F02\u5E38");
        }

        public Map<Integer, String> getMessages() {
            return messages;
        }

        public void setMessages(Map<Integer, String> messages) {
            this.messages = messages;
        }

        public String findMessage(int status) {
            String message = messages.get(status);
            return message == null ? "\u8BF7\u6C42\u5931\u8D25" : message;
        }
    }
}
```

- [ ] **Step 6: Implement TraceId context and filter**

Create `TraceContext.java`:

```java
package io.github.jacksonhua.lastjava.starter.web;

import java.util.UUID;
import java.util.regex.Pattern;
import javax.servlet.http.HttpServletRequest;

final class TraceContext {

    static final String MDC_KEY = "traceId";
    static final String REQUEST_ATTRIBUTE = TraceContext.class.getName() + ".traceId";
    private static final Pattern VALID_TRACE_ID =
        Pattern.compile("[A-Za-z0-9][A-Za-z0-9._:-]{0,127}");

    private TraceContext() {
    }

    static String newTraceId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    static boolean isValid(String traceId) {
        return traceId != null && VALID_TRACE_ID.matcher(traceId).matches();
    }

    static String current(HttpServletRequest request) {
        Object traceId = request.getAttribute(REQUEST_ATTRIBUTE);
        return traceId instanceof String ? (String) traceId : newTraceId();
    }
}
```

Create `TraceIdFilter.java`:

```java
package io.github.jacksonhua.lastjava.starter.web;

import java.io.IOException;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

final class TraceIdFilter extends OncePerRequestFilter {

    private final LegacyWebProperties properties;

    TraceIdFilter(LegacyWebProperties properties) {
        this.properties = properties;
    }

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {
        String previousTraceId = MDC.get(TraceContext.MDC_KEY);
        String traceId = resolveTraceId(request, previousTraceId);
        request.setAttribute(TraceContext.REQUEST_ATTRIBUTE, traceId);
        MDC.put(TraceContext.MDC_KEY, traceId);
        response.setHeader(properties.getTrace().getHeaderName(), traceId);

        try {
            filterChain.doFilter(request, response);
        } finally {
            if (previousTraceId == null) {
                MDC.remove(TraceContext.MDC_KEY);
            } else {
                MDC.put(TraceContext.MDC_KEY, previousTraceId);
            }
        }
    }

    private String resolveTraceId(HttpServletRequest request, String existingTraceId) {
        if (StringUtils.hasText(existingTraceId)) {
            return existingTraceId;
        }

        if (properties.getTrace().isTrustIncomingHeader()) {
            String incomingTraceId = request.getHeader(properties.getTrace().getHeaderName());
            if (TraceContext.isValid(incomingTraceId)) {
                return incomingTraceId;
            }
        }

        return TraceContext.newTraceId();
    }
}
```

- [ ] **Step 7: Implement success wrapping**

Create `ApiResponseBodyAdvice.java`:

```java
package io.github.jacksonhua.lastjava.starter.web;

import io.github.jacksonhua.lastjava.common.web.ApiResponse;
import io.github.jacksonhua.lastjava.common.web.SkipApiResponse;
import java.io.InputStream;
import java.io.OutputStream;
import javax.servlet.http.HttpServletRequest;
import org.springframework.core.MethodParameter;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.AbstractJackson2HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

final class ApiResponseBodyAdvice implements ResponseBodyAdvice<Object> {

    private final LegacyWebProperties properties;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    ApiResponseBodyAdvice(LegacyWebProperties properties) {
        this.properties = properties;
    }

    @Override
    public boolean supports(
        MethodParameter returnType,
        Class<? extends HttpMessageConverter<?>> converterType
    ) {
        if (!AbstractJackson2HttpMessageConverter.class.isAssignableFrom(converterType)) {
            return false;
        }

        Class<?> type = returnType.getParameterType();
        if (Void.TYPE.equals(type)
            || ApiResponse.class.isAssignableFrom(type)
            || ResponseEntity.class.isAssignableFrom(type)
            || Resource.class.isAssignableFrom(type)
            || StreamingResponseBody.class.isAssignableFrom(type)
            || InputStream.class.isAssignableFrom(type)
            || OutputStream.class.isAssignableFrom(type)
            || type.isArray()) {
            return false;
        }

        return !returnType.hasMethodAnnotation(SkipApiResponse.class)
            && !AnnotatedElementUtils.hasAnnotation(
                returnType.getContainingClass(),
                SkipApiResponse.class
            );
    }

    @Override
    public Object beforeBodyWrite(
        Object body,
        MethodParameter returnType,
        MediaType selectedContentType,
        Class<? extends HttpMessageConverter<?>> selectedConverterType,
        ServerHttpRequest request,
        ServerHttpResponse response
    ) {
        if (body instanceof ApiResponse || isExcluded(request)) {
            return body;
        }

        String traceId = TraceContext.newTraceId();
        if (request instanceof ServletServerHttpRequest) {
            HttpServletRequest servletRequest =
                ((ServletServerHttpRequest) request).getServletRequest();
            traceId = TraceContext.current(servletRequest);
        }

        return ApiResponse.success(
            properties.getResponse().getSuccessCode(),
            properties.getResponse().getSuccessMessage(),
            body,
            traceId
        );
    }

    private boolean isExcluded(ServerHttpRequest request) {
        String path = request.getURI().getPath();
        for (String pattern : properties.getResponse().getExcludePaths()) {
            if (pathMatcher.match(pattern, path)) {
                return true;
            }
        }
        return false;
    }
}
```

- [ ] **Step 8: Implement exception conversion**

Create `ApiExceptionHandler.java`:

```java
package io.github.jacksonhua.lastjava.starter.web;

import io.github.jacksonhua.lastjava.common.exception.ApiException;
import io.github.jacksonhua.lastjava.common.exception.ErrorCode;
import io.github.jacksonhua.lastjava.common.exception.ErrorCodeResolver;
import io.github.jacksonhua.lastjava.common.web.ApiResponse;
import javax.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.NoHandlerFoundException;

@RestControllerAdvice
public class ApiExceptionHandler {

    private final LegacyWebProperties properties;
    private final ObjectProvider<ErrorCodeResolver> resolvers;

    ApiExceptionHandler(
        LegacyWebProperties properties,
        ObjectProvider<ErrorCodeResolver> resolvers
    ) {
        this.properties = properties;
        this.resolvers = resolvers;
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiResponse<Void>> handleApiException(
        ApiException exception,
        HttpServletRequest request
    ) {
        return buildResponse(
            exception.getErrorCode(),
            exception.getHttpStatus(),
            request
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleException(
        Exception exception,
        HttpServletRequest request
    ) {
        int status = resolveStatus(exception);
        ErrorCode resolved = resolveErrorCode(exception);
        ErrorCode errorCode = resolved == null
            ? new SimpleErrorCode(status, properties.getError().findMessage(status))
            : resolved;
        return buildResponse(errorCode, status, request);
    }

    private ResponseEntity<ApiResponse<Void>> buildResponse(
        ErrorCode errorCode,
        int status,
        HttpServletRequest request
    ) {
        int responseStatus = properties.getResponse().getMode() == ResponseMode.FIXED_200
            ? 200
            : status;
        ApiResponse<Void> body = ApiResponse.failure(
            errorCode.getCode(),
            errorCode.getMessage(),
            TraceContext.current(request)
        );
        return ResponseEntity.status(responseStatus).body(body);
    }

    private ErrorCode resolveErrorCode(Exception exception) {
        for (ErrorCodeResolver resolver : resolvers) {
            ErrorCode resolved = resolver.resolve(exception);
            if (resolved != null) {
                return resolved;
            }
        }
        return null;
    }

    private int resolveStatus(Exception exception) {
        if (exception instanceof ResponseStatusException) {
            return ((ResponseStatusException) exception).getStatus().value();
        }
        if (exception instanceof NoHandlerFoundException) {
            return 404;
        }
        if (exception instanceof HttpRequestMethodNotSupportedException) {
            return 405;
        }
        if (exception instanceof HttpMediaTypeNotSupportedException) {
            return 415;
        }
        if (exception instanceof BindException
            || exception instanceof HttpMessageNotReadableException
            || exception instanceof MissingServletRequestParameterException
            || exception instanceof MethodArgumentTypeMismatchException) {
            return 400;
        }
        return 500;
    }

    private static final class SimpleErrorCode implements ErrorCode {
        private final int code;
        private final String message;

        private SimpleErrorCode(int code, String message) {
            this.code = code;
            this.message = message;
        }

        @Override
        public int getCode() {
            return code;
        }

        @Override
        public String getMessage() {
            return message;
        }
    }
}
```

- [ ] **Step 9: Implement auto-configuration**

Create `LegacyWebAutoConfiguration.java`:

```java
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
```

Create package-private condition:

```java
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
```

Create `ConditionalOnEnabledResponseIntegration.java`:

```java
package io.github.jacksonhua.lastjava.starter.web;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.context.annotation.Conditional;

@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Conditional(EnabledResponseIntegrationCondition.class)
@interface ConditionalOnEnabledResponseIntegration {
}
```

Create `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`:

```text
io.github.jacksonhua.lastjava.starter.web.LegacyWebAutoConfiguration
```

- [ ] **Step 10: Implement integration tests**

Create `StandardModeIntegrationTest.java`:

```java
package io.github.jacksonhua.lastjava.starter.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import io.github.jacksonhua.lastjava.starter.web.support.TestApplication;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(classes = TestApplication.class)
@AutoConfigureMockMvc
class StandardModeIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void wrapsOrdinaryJsonAndSharesTraceId() throws Exception {
        MvcResult result = mockMvc.perform(get("/test/ok"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.code").value(0))
            .andExpect(jsonPath("$.message").value("\u8BF7\u6C42\u6210\u529F"))
            .andExpect(jsonPath("$.data.value").value("ok"))
            .andReturn();

        String headerTraceId = result.getResponse().getHeader("X-Request-Id");
        String bodyTraceId = JsonPath.read(result.getResponse().getContentAsString(), "$.traceId");
        assertThat(headerTraceId).isNotBlank().isEqualTo(bodyTraceId);
        assertThat(MDC.get("traceId")).isNull();
    }

    @Test
    void doesNotTrustClientTraceHeaderByDefault() throws Exception {
        MvcResult result = mockMvc.perform(
                get("/test/ok").header("X-Request-Id", "client-forged")
            )
            .andExpect(status().isOk())
            .andReturn();

        assertThat(result.getResponse().getHeader("X-Request-Id"))
            .isNotEqualTo("client-forged");
    }

    @Test
    void passesThroughSkipApiResponse() throws Exception {
        mockMvc.perform(get("/test/raw"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.value").value("raw"))
            .andExpect(jsonPath("$.success").doesNotExist());
    }

    @Test
    void passesThroughExistingApiResponse() throws Exception {
        mockMvc.perform(get("/test/response"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.traceId").value("explicit-trace"))
            .andExpect(jsonPath("$.data.value").value("response"));
    }

    @Test
    void convertsApiExceptionWithRealStatus() throws Exception {
        mockMvc.perform(get("/test/error"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.code").value(40401))
            .andExpect(jsonPath("$.message").value("order not found"));
    }

    @Test
    void skipApiResponseDoesNotDisableErrorConversion() throws Exception {
        mockMvc.perform(get("/test/skip-error"))
            .andExpect(status().isNotFound())
            .andExpect(header().exists("X-Request-Id"))
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.code").value(40401));
    }

    @Test
    void convertsMissingParameterTo400WithoutRawMessage() throws Exception {
        mockMvc.perform(get("/test/required"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.code").value(400))
            .andExpect(jsonPath("$.message").value("\u8BF7\u6C42\u53C2\u6570\u9519\u8BEF"));
    }
}
```

Create `Fixed200ModeIntegrationTest.java`:

```java
package io.github.jacksonhua.lastjava.starter.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.jacksonhua.lastjava.starter.web.support.TestApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(
    classes = TestApplication.class,
    properties = "java-legacy.web.response.mode=FIXED_200"
)
@AutoConfigureMockMvc
class Fixed200ModeIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void convertsHandledApiExceptionToHttp200() throws Exception {
        mockMvc.perform(get("/test/error"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.code").value(40401))
            .andExpect(jsonPath("$.message").value("order not found"));
    }
}
```

Create `TrustedTraceHeaderIntegrationTest.java`:

```java
package io.github.jacksonhua.lastjava.starter.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.jacksonhua.lastjava.starter.web.support.TestApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(
    classes = TestApplication.class,
    properties = {
        "java-legacy.web.trace.trust-incoming-header=true",
        "java-legacy.web.trace.header-name=X-Correlation-Id"
    }
)
@AutoConfigureMockMvc
class TrustedTraceHeaderIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void reusesTrustedValidatedHeader() throws Exception {
        MvcResult result = mockMvc.perform(
                get("/test/ok").header("X-Correlation-Id", "client-trace-1")
            )
            .andExpect(status().isOk())
            .andReturn();

        assertThat(result.getResponse().getHeader("X-Correlation-Id"))
            .isEqualTo("client-trace-1");
    }

    @Test
    void rejectsInvalidTrustedHeaderValue() throws Exception {
        MvcResult result = mockMvc.perform(
                get("/test/ok").header("X-Correlation-Id", "bad trace with spaces")
            )
            .andExpect(status().isOk())
            .andReturn();

        assertThat(result.getResponse().getHeader("X-Correlation-Id"))
            .isNotEqualTo("bad trace with spaces");
    }
}
```

Create `ConfiguredResponseIntegrationTest.java`:

```java
package io.github.jacksonhua.lastjava.starter.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.jacksonhua.lastjava.common.exception.ErrorCode;
import io.github.jacksonhua.lastjava.common.exception.ErrorCodeResolver;
import io.github.jacksonhua.lastjava.starter.web.support.TestApplication;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(
    classes = {
        TestApplication.class,
        ConfiguredResponseIntegrationTest.ResolverConfiguration.class
    },
    properties = {
        "java-legacy.web.response.success-code=7",
        "java-legacy.web.response.success-message=configured success",
        "java-legacy.web.response.exclude-paths=/test/excluded/**",
        "java-legacy.web.error.messages.400=configured bad request"
    }
)
@AutoConfigureMockMvc
class ConfiguredResponseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @TestConfiguration
    static class ResolverConfiguration {

        @Bean
        ErrorCodeResolver errorCodeResolver() {
            return throwable -> throwable instanceof IllegalArgumentException
                ? new ErrorCode() {
                    @Override
                    public int getCode() {
                        return 40901;
                    }

                    @Override
                    public String getMessage() {
                        return "mapped exception";
                    }
                }
                : null;
        }
    }

    @Test
    void appliesConfiguredSuccessValues() throws Exception {
        mockMvc.perform(get("/test/ok"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(7))
            .andExpect(jsonPath("$.message").value("configured success"));
    }

    @Test
    void bypassesConfiguredExcludePath() throws Exception {
        mockMvc.perform(get("/test/excluded"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.value").value("excluded"))
            .andExpect(jsonPath("$.success").doesNotExist());
    }

    @Test
    void appliesConfiguredFallbackMessage() throws Exception {
        mockMvc.perform(get("/test/required"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value(400))
            .andExpect(jsonPath("$.message").value("configured bad request"));
    }

    @Test
    void userResolverWinsAndRawExceptionMessageDoesNotLeak() throws Exception {
        MvcResult result = mockMvc.perform(get("/test/mapped"))
            .andExpect(status().isInternalServerError())
            .andExpect(jsonPath("$.code").value(40901))
            .andExpect(jsonPath("$.message").value("mapped exception"))
            .andReturn();

        assertThat(JsonPath.read(
            result.getResponse().getContentAsString(),
            "$.message"
        )).isEqualTo("mapped exception");
    }
}
```

- [ ] **Step 11: Run focused GREEN**

Run:

```powershell
.\mvnw.cmd -B -pl framework/java-legacy-starters/starter-web -am test
```

Expected: all auto-configuration and MockMvc tests pass.

- [ ] **Step 12: Manage artifacts and update Maven verification**

Add to `framework/java-legacy-dependencies/pom.xml`:

```xml
<dependency>
    <groupId>io.github.jacksonhua</groupId>
    <artifactId>starter-web</artifactId>
    <version>${java-legacy.version}</version>
</dependency>
```

Extend `scripts/verify-maven-model.ps1` to check:

```powershell
$starterWebPomPath = Join-Path $root "framework/java-legacy-starters/starter-web/pom.xml"
$starterWebPomText = Get-Content -Raw $starterWebPomPath
$autoConfigurationImportsPath = Join-Path $root `
    "framework/java-legacy-starters/starter-web/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports"
$autoConfigurationImports = Get-Content -Raw $autoConfigurationImportsPath

$requiredBomValues = @(
    "<artifactId>spring-boot-dependencies</artifactId>",
    '<version>${spring-boot.version}</version>',
    "<spring-boot.version>2.7.18</spring-boot.version>",
    "<scope>import</scope>",
    "<artifactId>common-exception</artifactId>",
    "<artifactId>common-web</artifactId>",
    "<artifactId>starter-web</artifactId>",
    '<version>${java-legacy.version}</version>'
)

$requiredStarterWebValues = @(
    "<artifactId>starter-web</artifactId>",
    "<version>0.1.0-SNAPSHOT</version>"
)

foreach ($requiredValue in $requiredStarterWebValues) {
    if (-not $starterWebPomText.Contains($requiredValue)) {
        throw "starter-web POM is missing: $requiredValue"
    }
}

if (-not $autoConfigurationImports.Contains(
    "io.github.jacksonhua.lastjava.starter.web.LegacyWebAutoConfiguration"
)) {
    throw "AutoConfiguration.imports is missing LegacyWebAutoConfiguration"
}
```

Use module-oriented failure messages.

- [ ] **Step 13: Document configuration and behavior**

Create `framework/java-legacy-starters/starter-web/README.md` with dependency usage and:

````markdown
```properties
java-legacy.web.response.mode=STANDARD
java-legacy.web.response.success-code=0
java-legacy.web.response.success-message=请求成功
java-legacy.web.response.exclude-paths=/files/**,/stream/**
java-legacy.web.trace.header-name=X-Request-Id
java-legacy.web.trace.trust-incoming-header=false
java-legacy.web.error.messages.400=请求参数错误
```

`OFF` 不注册响应 Advice、异常处理 Advice 或 TraceId Filter。
````

Update `docs/CONTRACTS.md` with:

- Public configuration keys and defaults.
- Mode semantics.
- TraceId trust/validation and MDC cleanup.
- Advice pass-through boundaries.
- Error resolver order and fallback.

- [ ] **Step 14: Update live project state**

Remove `feat/phase1-starter-web` from `TODO.md`.

Set `M1-03` in `progress/data/progress.json` to `done` with `updatedAt: "2026-12-13"`.

- [ ] **Step 15: Run full acceptance**

Run:

```powershell
.\scripts\verify-maven-model.ps1
.\scripts\verify-phase0.ps1
```

Expected: all Common, Starter, and sample tests pass on Java 8.

- [ ] **Step 16: Commit**

```powershell
git add framework/pom.xml framework/java-legacy-dependencies/pom.xml framework/java-legacy-starters scripts/verify-maven-model.ps1 docs/CONTRACTS.md TODO.md progress/data/progress.json
git commit -m "feat: add starter web auto-configuration"
```
