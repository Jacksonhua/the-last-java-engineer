# Phase 1 Common Exception Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add the pure-Java `common-exception` module with `ErrorCode`, `ApiException`, and `ErrorCodeResolver`.

**Architecture:** Add `java-legacy-common` as a Maven aggregator under Framework and `common-exception` as its first child module. The module inherits `java-legacy-parent`, has no Spring dependency, and exposes immutable error metadata plus an application-owned resolver contract.

**Tech Stack:** Java 8, Maven 3.9.9 Wrapper, JUnit 5, AssertJ, Spring Boot 2.7.18 dependency management.

## Global Constraints

- Java 8 is the compile and runtime baseline.
- Spring Boot dependency management remains exactly `2.7.18`.
- Maven groupId is `io.github.jacksonhua`.
- Root package is `io.github.jacksonhua.lastjava`.
- Initial artifact version is `0.1.0-SNAPSHOT`.
- `common-exception` must not depend on Spring or Spring Web.
- No business error-code catalog is introduced.
- No `common-core`, `common-web`, or Starter module is created in this task.
- Public APIs and tests use English identifiers.
- Documentation is Chinese-first.

### Task 1: Implement Common Exception

**Files:**
- Modify: `framework/pom.xml`
- Modify: `framework/java-legacy-dependencies/pom.xml`
- Modify: `scripts/verify-maven-model.ps1`
- Modify: `docs/CONTRACTS.md`
- Modify: `TODO.md`
- Modify: `progress/data/progress.json`
- Create: `framework/java-legacy-common/pom.xml`
- Create: `framework/java-legacy-common/common-exception/pom.xml`
- Create: `framework/java-legacy-common/common-exception/README.md`
- Create: `framework/java-legacy-common/common-exception/src/main/java/io/github/jacksonhua/lastjava/common/exception/ErrorCode.java`
- Create: `framework/java-legacy-common/common-exception/src/main/java/io/github/jacksonhua/lastjava/common/exception/ApiException.java`
- Create: `framework/java-legacy-common/common-exception/src/main/java/io/github/jacksonhua/lastjava/common/exception/ErrorCodeResolver.java`
- Create: `framework/java-legacy-common/common-exception/src/test/java/io/github/jacksonhua/lastjava/common/exception/ApiExceptionTest.java`
- Create: `framework/java-legacy-common/common-exception/src/test/java/io/github/jacksonhua/lastjava/common/exception/ErrorCodeResolverTest.java`

**Interfaces:**
- Consumes: `java-legacy-parent`, Java 8 compiler/test configuration, Spring Boot-managed JUnit 5 and AssertJ versions.
- Produces: `ErrorCode` with `int getCode()` and `String getMessage()`.
- Produces: `ApiException` with `ErrorCode getErrorCode()` and `int getHttpStatus()`.
- Produces: functional `ErrorCodeResolver` with `ErrorCode resolve(Throwable throwable)`; `null` means no mapping.

- [ ] **Step 1: Create the failing unit tests first**

Create `ApiExceptionTest.java`:

```java
package io.github.jacksonhua.lastjava.common.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class ApiExceptionTest {

    private enum TestError implements ErrorCode {
        RESOURCE_NOT_FOUND(404, "resource not found");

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

    @Test
    void exposesErrorCodeMessageAndHttpStatus() {
        ApiException exception = new ApiException(TestError.RESOURCE_NOT_FOUND, 404);

        assertThat(exception.getErrorCode()).isSameAs(TestError.RESOURCE_NOT_FOUND);
        assertThat(exception.getHttpStatus()).isEqualTo(404);
        assertThat(exception.getMessage()).isEqualTo("resource not found");
    }

    @Test
    void preservesCause() {
        IllegalStateException cause = new IllegalStateException("storage unavailable");
        ApiException exception = new ApiException(TestError.RESOURCE_NOT_FOUND, 503, cause);

        assertThat(exception.getCause()).isSameAs(cause);
    }

    @Test
    void rejectsNullErrorCode() {
        assertThatThrownBy(() -> new ApiException(null, 500))
            .isInstanceOf(NullPointerException.class)
            .hasMessage("errorCode must not be null");
    }

    @Test
    void rejectsNullErrorMessage() {
        ErrorCode brokenErrorCode = new ErrorCode() {
            @Override
            public int getCode() {
                return 500;
            }

            @Override
            public String getMessage() {
                return null;
            }
        };

        assertThatThrownBy(() -> new ApiException(brokenErrorCode, 500))
            .isInstanceOf(NullPointerException.class)
            .hasMessage("errorCode.message must not be null");
    }

    @Test
    void rejectsOutOfRangeHttpStatus() {
        assertThatThrownBy(() -> new ApiException(TestError.RESOURCE_NOT_FOUND, 99))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("httpStatus must be between 100 and 599");
        assertThatThrownBy(() -> new ApiException(TestError.RESOURCE_NOT_FOUND, 600))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("httpStatus must be between 100 and 599");
    }
}
```

Create `ErrorCodeResolverTest.java`:

```java
package io.github.jacksonhua.lastjava.common.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ErrorCodeResolverTest {

    private enum TestError implements ErrorCode {
        MAPPED(410, "mapped");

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

    @Test
    void resolvesMappedThrowable() {
        IllegalArgumentException failure = new IllegalArgumentException("bad input");
        ErrorCodeResolver resolver = throwable -> throwable == failure ? TestError.MAPPED : null;

        assertThat(resolver.resolve(failure)).isSameAs(TestError.MAPPED);
    }

    @Test
    void nullMeansNoMapping() {
        ErrorCodeResolver resolver = throwable -> null;

        assertThat(resolver.resolve(new IllegalStateException("unmapped"))).isNull();
    }
}
```

- [ ] **Step 2: Run the focused tests and verify RED**

Run:

```powershell
.\mvnw.cmd -B -pl framework/java-legacy-common/common-exception -am test
```

Expected: FAIL because the module and production classes do not exist.

- [ ] **Step 3: Create the Common aggregator and module POMs**

Create `framework/java-legacy-common/pom.xml`:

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

    <artifactId>java-legacy-common</artifactId>
    <packaging>pom</packaging>

    <name>Java Legacy Common</name>

    <modules>
        <module>common-exception</module>
    </modules>
</project>
```

Create `framework/java-legacy-common/common-exception/pom.xml`:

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

    <artifactId>common-exception</artifactId>
    <packaging>jar</packaging>

    <name>Java Legacy Common Exception</name>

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

Add `<module>java-legacy-common</module>` to `framework/pom.xml` after `java-legacy-parent`.

- [ ] **Step 4: Implement the public contracts**

Create `ErrorCode.java`:

```java
package io.github.jacksonhua.lastjava.common.exception;

/**
 * User-owned error metadata. HTTP status is intentionally not part of this type.
 */
public interface ErrorCode {

    int getCode();

    String getMessage();
}
```

Create `ApiException.java`:

```java
package io.github.jacksonhua.lastjava.common.exception;

import java.util.Objects;

/**
 * Exception carrying user-owned error metadata and an explicit HTTP status.
 */
public class ApiException extends RuntimeException {

    private final ErrorCode errorCode;
    private final int httpStatus;

    public ApiException(ErrorCode errorCode, int httpStatus) {
        this(errorCode, httpStatus, null);
    }

    public ApiException(ErrorCode errorCode, int httpStatus, Throwable cause) {
        super(requireMessage(errorCode), cause);

        if (httpStatus < 100 || httpStatus > 599) {
            throw new IllegalArgumentException("httpStatus must be between 100 and 599");
        }

        this.errorCode = errorCode;
        this.httpStatus = httpStatus;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public int getHttpStatus() {
        return httpStatus;
    }

    private static String requireMessage(ErrorCode errorCode) {
        Objects.requireNonNull(errorCode, "errorCode must not be null");
        return Objects.requireNonNull(errorCode.getMessage(), "errorCode.message must not be null");
    }
}
```

Create `ErrorCodeResolver.java`:

```java
package io.github.jacksonhua.lastjava.common.exception;

/**
 * Maps a framework-thrown exception to application-owned error metadata.
 * Returning {@code null} means that no mapping exists.
 */
@FunctionalInterface
public interface ErrorCodeResolver {

    ErrorCode resolve(Throwable throwable);
}
```

- [ ] **Step 5: Run the focused tests and verify GREEN**

Run:

```powershell
.\mvnw.cmd -B -pl framework/java-legacy-common/common-exception -am test
```

Expected: PASS with 7 tests and no failures.

- [ ] **Step 6: Manage the module version in the BOM**

Add this entry inside `framework/java-legacy-dependencies/pom.xml` `dependencyManagement/dependencies`:

```xml
<dependency>
    <groupId>io.github.jacksonhua</groupId>
    <artifactId>common-exception</artifactId>
    <version>${java-legacy.version}</version>
</dependency>
```

Extend `scripts/verify-maven-model.ps1` to require:

```powershell
$dependenciesPomText.Contains("<artifactId>common-exception</artifactId>")
$dependenciesPomText.Contains("<version>`${java-legacy.version}</version>")
$parentPomText.Contains("<artifactId>common-exception</artifactId>")
$parentPomText.Contains("<version>0.1.0-SNAPSHOT</version>")
```

Store the dependencies POM text in `$dependenciesPomText` before these checks.

- [ ] **Step 7: Document the module contract**

Create `framework/java-legacy-common/common-exception/README.md` with:

````markdown
# Common Exception

纯 Java 异常契约模块，不依赖 Spring。

## 使用方式

```java
public enum OrderError implements ErrorCode {
    ORDER_NOT_FOUND(40401, "订单不存在");

    private final int code;
    private final String message;

    OrderError(int code, String message) {
        this.code = code;
        this.message = message;
    }

    public int getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}
```

```java
throw new ApiException(OrderError.ORDER_NOT_FOUND, 404);
```

`ErrorCodeResolver` 返回 `null` 表示没有映射，调用方继续使用后续解析规则。
````

Update `docs/CONTRACTS.md` with the package and exact method signatures:

```text
package: io.github.jacksonhua.lastjava.common.exception
ErrorCode: int getCode(); String getMessage()
ApiException: ErrorCode getErrorCode(); int getHttpStatus()
ErrorCodeResolver: ErrorCode resolve(Throwable throwable); null means no mapping
```

- [ ] **Step 8: Update live project state**

In `TODO.md`, remove the completed `feat/phase1-common-exception` item.

In `progress/data/progress.json`, set `M1-01` to `done` with `updatedAt: "2026-12-13"`.

- [ ] **Step 9: Run full acceptance**

Run:

```powershell
.\scripts\verify-maven-model.ps1
.\scripts\verify-phase0.ps1
```

Expected: both commands exit with code 0; `common-exception` tests and the existing sample tests pass.

- [ ] **Step 10: Commit**

```powershell
git add framework/pom.xml framework/java-legacy-dependencies/pom.xml framework/java-legacy-common scripts/verify-maven-model.ps1 docs/CONTRACTS.md TODO.md progress/data/progress.json
git commit -m "feat: add common exception contracts"
```
