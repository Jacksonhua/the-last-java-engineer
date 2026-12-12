# Phase 1 Common Web Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add the pure-Java `common-web` contracts `ApiResponse<T>` and `@SkipApiResponse`.

**Architecture:** Add `common-web` as the second child of `java-legacy-common`. It owns only immutable response data and an opt-out marker; Spring MVC conversion remains in `starter-web`.

**Tech Stack:** Java 8, Maven Wrapper, JUnit 5, AssertJ, Spring Boot 2.7.18 dependency management.

## Global Constraints

- Java 8 is the compile and runtime baseline.
- Spring Boot dependency management remains `2.7.18`.
- `common-web` has no production dependency on Spring, Jackson, or Starter modules.
- `ApiResponse<T>` fields are exactly `success`, `code`, `message`, `data`, `traceId`.
- `code` is always an integer and `message` is always a string.
- Success default values are code `0` and message `请求成功`.
- Custom success code/message must be supplied explicitly by callers, allowing the Starter to use configuration.
- `@SkipApiResponse` skips only successful return-value wrapping; Starter error handling remains active.
- No `errors`, `details`, or business catalog field is added.

### Task 1: Implement Common Web Contracts

**Files:**
- Modify: `framework/java-legacy-common/pom.xml`
- Modify: `framework/java-legacy-dependencies/pom.xml`
- Modify: `scripts/verify-maven-model.ps1`
- Modify: `docs/CONTRACTS.md`
- Modify: `TODO.md`
- Modify: `progress/data/progress.json`
- Create: `framework/java-legacy-common/common-web/pom.xml`
- Create: `framework/java-legacy-common/common-web/README.md`
- Create: `framework/java-legacy-common/common-web/src/main/java/io/github/jacksonhua/lastjava/common/web/ApiResponse.java`
- Create: `framework/java-legacy-common/common-web/src/main/java/io/github/jacksonhua/lastjava/common/web/SkipApiResponse.java`
- Create: `framework/java-legacy-common/common-web/src/test/java/io/github/jacksonhua/lastjava/common/web/ApiResponseTest.java`
- Create: `framework/java-legacy-common/common-web/src/test/java/io/github/jacksonhua/lastjava/common/web/SkipApiResponseTest.java`

**Interfaces:**
- Consumes: Java 8 and Parent-managed test dependencies.
- Produces: `ApiResponse<T>` with `boolean isSuccess()`, `int getCode()`, `String getMessage()`, `T getData()`, and `String getTraceId()`.
- Produces: static `success(T data, String traceId)` with defaults code `0`, message `请求成功`.
- Produces: static `success(int code, String message, T data, String traceId)` for custom success values.
- Produces: static `failure(int code, String message, String traceId)`.
- Produces: runtime class/method annotation `@SkipApiResponse`.

- [ ] **Step 1: Write the failing tests first**

Create `ApiResponseTest.java`:

```java
package io.github.jacksonhua.lastjava.common.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class ApiResponseTest {

    @Test
    void successUsesDefaultCodeAndMessage() {
        ApiResponse<String> response = ApiResponse.success("payload", "trace-1");

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isZero();
        assertThat(response.getMessage()).isEqualTo("\u8BF7\u6C42\u6210\u529F");
        assertThat(response.getData()).isEqualTo("payload");
        assertThat(response.getTraceId()).isEqualTo("trace-1");
    }

    @Test
    void successSupportsCustomCodeAndMessage() {
        ApiResponse<String> response = ApiResponse.success(7, "stored", "payload", "trace-2");

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo(7);
        assertThat(response.getMessage()).isEqualTo("stored");
        assertThat(response.getData()).isEqualTo("payload");
        assertThat(response.getTraceId()).isEqualTo("trace-2");
    }

    @Test
    void failureHasNoData() {
        ApiResponse<String> response = ApiResponse.failure(404, "resource not found", "trace-3");

        assertThat(response.isSuccess()).isFalse();
        assertThat(response.getCode()).isEqualTo(404);
        assertThat(response.getMessage()).isEqualTo("resource not found");
        assertThat(response.getData()).isNull();
        assertThat(response.getTraceId()).isEqualTo("trace-3");
    }

    @Test
    void rejectsNullMessage() {
        assertThatThrownBy(() -> ApiResponse.success(0, null, "payload", "trace-4"))
            .isInstanceOf(NullPointerException.class)
            .hasMessage("message must not be null");
    }

    @Test
    void rejectsNullTraceId() {
        assertThatThrownBy(() -> ApiResponse.failure(500, "error", null))
            .isInstanceOf(NullPointerException.class)
            .hasMessage("traceId must not be null");
    }

    @Test
    void allowsNullSuccessData() {
        ApiResponse<Object> response = ApiResponse.success(null, "trace-5");

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getData()).isNull();
    }
}
```

Create `SkipApiResponseTest.java`:

```java
package io.github.jacksonhua.lastjava.common.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.Test;

class SkipApiResponseTest {

    @Test
    void isAvailableAtRuntime() {
        Retention retention = SkipApiResponse.class.getAnnotation(Retention.class);

        assertThat(retention).isNotNull();
        assertThat(retention.value()).isEqualTo(RetentionPolicy.RUNTIME);
    }

    @Test
    void targetsTypesAndMethods() {
        Target target = SkipApiResponse.class.getAnnotation(Target.class);

        assertThat(target).isNotNull();
        assertThat(target.value()).containsExactlyInAnyOrder(ElementType.TYPE, ElementType.METHOD);
    }
}
```

- [ ] **Step 2: Run RED**

Run:

```powershell
.\mvnw.cmd -B -pl framework/java-legacy-common/common-web -am test
```

Expected: FAIL because `common-web` is not yet in the Maven reactor and the contracts do not exist.

- [ ] **Step 3: Add the module POM**

Create `framework/java-legacy-common/common-web/pom.xml`:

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

    <artifactId>common-web</artifactId>
    <packaging>jar</packaging>

    <name>Java Legacy Common Web</name>

    <dependencies>
        <dependency>
            <groupId>org.junit.jupiter</groupId>
            <artifactId>junit-jupiter</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.assertj</groupId>
            <artifactId>assertj-core</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>
</project>
```

Add `<module>common-web</module>` to `framework/java-legacy-common/pom.xml`.

- [ ] **Step 4: Implement ApiResponse**

Create `ApiResponse.java`:

```java
package io.github.jacksonhua.lastjava.common.web;

import java.util.Objects;

/**
 * Immutable response envelope shared by all HTTP API outcomes.
 */
public final class ApiResponse<T> {

    private static final int DEFAULT_SUCCESS_CODE = 0;
    private static final String DEFAULT_SUCCESS_MESSAGE = "\u8BF7\u6C42\u6210\u529F";

    private final boolean success;
    private final int code;
    private final String message;
    private final T data;
    private final String traceId;

    private ApiResponse(boolean success, int code, String message, T data, String traceId) {
        this.success = success;
        this.code = code;
        this.message = Objects.requireNonNull(message, "message must not be null");
        this.data = data;
        this.traceId = Objects.requireNonNull(traceId, "traceId must not be null");
    }

    public static <T> ApiResponse<T> success(T data, String traceId) {
        return success(DEFAULT_SUCCESS_CODE, DEFAULT_SUCCESS_MESSAGE, data, traceId);
    }

    public static <T> ApiResponse<T> success(int code, String message, T data, String traceId) {
        return new ApiResponse<T>(true, code, message, data, traceId);
    }

    public static <T> ApiResponse<T> failure(int code, String message, String traceId) {
        return new ApiResponse<T>(false, code, message, null, traceId);
    }

    public boolean isSuccess() {
        return success;
    }

    public int getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    public T getData() {
        return data;
    }

    public String getTraceId() {
        return traceId;
    }
}
```

- [ ] **Step 5: Implement the opt-out annotation**

Create `SkipApiResponse.java`:

```java
package io.github.jacksonhua.lastjava.common.web;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Skips automatic success-response wrapping without disabling error conversion.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
public @interface SkipApiResponse {
}
```

- [ ] **Step 6: Run GREEN**

Run:

```powershell
.\mvnw.cmd -B -pl framework/java-legacy-common/common-web -am test
```

Expected: PASS with 8 tests and no failures.

- [ ] **Step 7: Manage the module and clean Maven-model verification names**

Add this entry to `framework/java-legacy-dependencies/pom.xml`:

```xml
<dependency>
    <groupId>io.github.jacksonhua</groupId>
    <artifactId>common-web</artifactId>
    <version>${java-legacy.version}</version>
</dependency>
```

In `scripts/verify-maven-model.ps1`:

```powershell
$dependenciesPomText = Get-Content -Raw (Join-Path $root "framework/java-legacy-dependencies/pom.xml")
$commonExceptionPomPath = Join-Path $root "framework/java-legacy-common/common-exception/pom.xml"
$commonWebPomPath = Join-Path $root "framework/java-legacy-common/common-web/pom.xml"
$commonExceptionPomText = Get-Content -Raw $commonExceptionPomPath
$commonWebPomText = Get-Content -Raw $commonWebPomPath
```

Require the managed BOM entries:

```powershell
$requiredBomValues = @(
    "<artifactId>spring-boot-dependencies</artifactId>",
    '<version>${spring-boot.version}</version>',
    "<spring-boot.version>2.7.18</spring-boot.version>",
    "<scope>import</scope>",
    "<artifactId>common-exception</artifactId>",
    "<artifactId>common-web</artifactId>",
    '<version>${java-legacy.version}</version>'
)
```

Replace the old `$parentPomText` / `$requiredParentValues` block with:

```powershell
$requiredCommonExceptionValues = @(
    "<artifactId>common-exception</artifactId>",
    "<version>0.1.0-SNAPSHOT</version>"
)

foreach ($requiredValue in $requiredCommonExceptionValues) {
    if (-not $commonExceptionPomText.Contains($requiredValue)) {
        throw "common-exception POM is missing: $requiredValue"
    }
}

$requiredCommonWebValues = @(
    "<artifactId>common-web</artifactId>",
    "<version>0.1.0-SNAPSHOT</version>"
)

foreach ($requiredValue in $requiredCommonWebValues) {
    if (-not $commonWebPomText.Contains($requiredValue)) {
        throw "common-web POM is missing: $requiredValue"
    }
}
```

- [ ] **Step 8: Document common-web**

Create `framework/java-legacy-common/common-web/README.md`:

````markdown
# Common Web

纯 Java 响应契约模块，不依赖 Spring MVC。

```java
ApiResponse<OrderDto> response = ApiResponse.success(order, traceId);
```

成功默认使用 `code=0` 和 `message=请求成功`。需要配置化时使用：

```java
ApiResponse.success(successCode, successMessage, data, traceId);
```

```java
@SkipApiResponse
@GetMapping("/raw")
public byte[] raw() {
    return content;
}
```

`@SkipApiResponse` 只影响成功响应包装，不关闭异常转换。
````

Update `docs/CONTRACTS.md` with the package, factory methods, accessors, defaults, and annotation targets.

- [ ] **Step 9: Update live project state**

Remove `feat/phase1-common-web` from `TODO.md`.

Set `M1-02` in `progress/data/progress.json` to `done` with `updatedAt: "2026-12-13"`.

- [ ] **Step 10: Run full acceptance**

Run:

```powershell
.\scripts\verify-maven-model.ps1
.\scripts\verify-phase0.ps1
```

Expected: both exit with code 0; common-exception 7 tests, common-web 8 tests, and sample-web 1 test pass.

- [ ] **Step 11: Commit**

```powershell
git add framework/java-legacy-common framework/java-legacy-dependencies/pom.xml scripts/verify-maven-model.ps1 docs/CONTRACTS.md TODO.md progress/data/progress.json
git commit -m "feat: add common web contracts"
```
