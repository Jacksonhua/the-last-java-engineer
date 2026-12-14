# Phase 1 Response Contract Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Prove that an application can consume the M1 contracts through `starter-web` alone and expose the documented behavior in STANDARD, FIXED_200, and OFF modes.

**Architecture:** `sample-web` replaces direct Spring MVC startup dependency with `starter-web`, exercising real auto-configuration. A separate external Maven fixture imports only the Dependencies BOM and declares versionless `starter-web`, proving the public consumption path.

**Tech Stack:** Java 8, Spring Boot 2.7.18, Maven Wrapper, JUnit 5, AssertJ, TestRestTemplate.

## Global Constraints

- Java 8 and Spring Boot `2.7.18` remain fixed.
- Public compile consumption uses versionless `starter-web` through `java-legacy-dependencies`.
- `sample-web` must not declare direct Spring MVC/Web dependencies.
- STANDARD preserves real HTTP status and wraps safe JSON.
- FIXED_200 changes only handled `ApiException` and resolver-mapped application errors.
- OFF leaves controller responses untouched.
- Existing `ApiResponse` TraceId is normalized to the request TraceId.
- Raw exception details never appear in responses.
- Phase 1 ends after this task; human approval resumes before Phase 2.
- One task uses one feature branch.

### Task 1: Verify End-to-End Response Contract

**Files:**
- Modify: `framework/java-legacy-samples/sample-web/pom.xml`
- Modify: `framework/java-legacy-samples/sample-web/src/test/java/io/github/jacksonhua/lastjava/sample/web/HealthControllerTest.java`
- Modify: `README.md`
- Modify: `TODO.md`
- Modify: `docs/CONTRACTS.md`
- Modify: `scripts/fixtures/consumer-smoke/pom.xml`
- Modify: `scripts/verify-consumer.ps1`
- Modify: `progress/data/progress.json`
- Create: `framework/java-legacy-samples/sample-web/README.md`
- Create: `framework/java-legacy-samples/sample-web/src/test/java/io/github/jacksonhua/lastjava/sample/web/support/ModeTestController.java`
- Create: `framework/java-legacy-samples/sample-web/src/test/java/io/github/jacksonhua/lastjava/sample/web/StandardModeContractTest.java`
- Create: `framework/java-legacy-samples/sample-web/src/test/java/io/github/jacksonhua/lastjava/sample/web/Fixed200ModeContractTest.java`
- Create: `framework/java-legacy-samples/sample-web/src/test/java/io/github/jacksonhua/lastjava/sample/web/OffModeContractTest.java`

**Interfaces:**
- Consumes: `io.github.jacksonhua:starter-web:0.1.0-SNAPSHOT`.
- Produces: executable sample using no direct Spring MVC dependency.
- Produces: external consumer fixture that resolves `starter-web`, Common modules, and Spring Boot `2.7.18` from the BOM.

- [ ] **Step 1: Write the failing end-to-end tests**

Modify `HealthControllerTest.java`:

```java
package io.github.jacksonhua.lastjava.sample.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class HealthControllerTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void healthEndpointUsesStandardEnvelopeAndSharedTraceId() {
        ResponseEntity<Map> response = restTemplate.getForEntity("/api/health", Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("success")).isEqualTo(true);
        assertThat(response.getBody().get("code")).isEqualTo(0);
        assertThat(response.getBody().get("message")).isEqualTo("\u8BF7\u6C42\u6210\u529F");

        Object data = response.getBody().get("data");
        assertThat(data).isInstanceOf(Map.class);
        assertThat(((Map<?, ?>) data).get("status")).isEqualTo("UP");
        assertThat(((Map<?, ?>) data).get("service")).isEqualTo("java-legacy-sample-web");

        String headerTraceId = response.getHeaders().getFirst("X-Request-Id");
        assertThat(headerTraceId).isNotBlank();
        assertThat(response.getBody().get("traceId")).isEqualTo(headerTraceId);
    }
}
```

Create `ModeTestController.java`:

```java
package io.github.jacksonhua.lastjava.sample.web.support;

import io.github.jacksonhua.lastjava.common.exception.ApiException;
import io.github.jacksonhua.lastjava.common.exception.ErrorCode;
import java.util.Collections;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/mode")
public class ModeTestController {

    private enum ModeError implements ErrorCode {
        CONFLICT(40901, "mode conflict");

        private final int code;
        private final String message;

        ModeError(int code, String message) {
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

    @GetMapping("/error")
    public Map<String, String> error() {
        throw new ApiException(ModeError.CONFLICT, 409);
    }
}
```

Create `StandardModeContractTest.java`:

```java
package io.github.jacksonhua.lastjava.sample.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class StandardModeContractTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void preservesApiExceptionStatusAndUsesEnvelope() {
        ResponseEntity<Map> response = restTemplate.getForEntity("/api/mode/error", Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("success")).isEqualTo(false);
        assertThat(response.getBody().get("code")).isEqualTo(40901);
        assertThat(response.getBody().get("message")).isEqualTo("mode conflict");

        String headerTraceId = response.getHeaders().getFirst("X-Request-Id");
        assertThat(headerTraceId).isNotBlank();
        assertThat(response.getBody().get("traceId")).isEqualTo(headerTraceId);
    }
}
```

Create `Fixed200ModeContractTest.java`:

```java
package io.github.jacksonhua.lastjava.sample.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "java-legacy.web.response.mode=FIXED_200"
)
class Fixed200ModeContractTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void handledApiExceptionReturnsHttp200WithBusinessFailure() {
        ResponseEntity<Map> response = restTemplate.getForEntity("/api/mode/error", Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("success")).isEqualTo(false);
        assertThat(response.getBody().get("code")).isEqualTo(40901);
    }
}
```

Create `OffModeContractTest.java`:

```java
package io.github.jacksonhua.lastjava.sample.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "java-legacy.web.response.mode=OFF"
)
class OffModeContractTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void leavesOrdinaryControllerResponseUntouched() {
        ResponseEntity<Map> response = restTemplate.getForEntity("/api/mode/ok", Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("value")).isEqualTo("ok");
        assertThat(response.getBody()).doesNotContainKey("success");
        assertThat(response.getHeaders().getFirst("X-Request-Id")).isNull();
    }
}
```

- [ ] **Step 2: Run RED**

Change `sample-web/pom.xml` only enough to add `starter-web` later? Keep tests first:

```powershell
.\mvnw.cmd -B -pl framework/java-legacy-samples/sample-web -am test
```

Expected: FAIL because `sample-web` does not consume `starter-web`, so assertions on the envelope and modes fail.

- [ ] **Step 3: Use starter-web as the only web dependency**

In `sample-web/pom.xml`, replace:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-web</artifactId>
</dependency>
```

with:

```xml
<dependency>
    <groupId>io.github.jacksonhua</groupId>
    <artifactId>starter-web</artifactId>
</dependency>
```

Add an explicit execution ID:

```xml
<execution>
    <id>repackage-sample</id>
    <goals>
        <goal>repackage</goal>
    </goals>
</execution>
```

- [ ] **Step 4: Run GREEN**

Run:

```powershell
.\mvnw.cmd -B -pl framework/java-legacy-samples/sample-web -am test
```

Expected: existing health test, Standard, Fixed200, and Off contract tests pass.

- [ ] **Step 5: Make the external consumer use starter-web**

In `scripts/fixtures/consumer-smoke/pom.xml`, replace the direct `spring-boot-starter-web` dependency with:

```xml
<dependencies>
    <dependency>
        <groupId>io.github.jacksonhua</groupId>
        <artifactId>starter-web</artifactId>
    </dependency>
</dependencies>
```

Update `scripts/verify-consumer.ps1`:

```powershell
$dependencyList = Join-Path $root "target/consumer-dependency-list.txt"

& $mvnw -q install -DskipTests
if ($LASTEXITCODE -ne 0) {
    throw "Framework local install failed"
}

& $mvnw -q -f (Join-Path $root "framework/java-legacy-dependencies/pom.xml") install
if ($LASTEXITCODE -ne 0) {
    throw "BOM install failed"
}

& $mvnw -q -f $consumerPom dependency:resolve
if ($LASTEXITCODE -ne 0) {
    throw "External BOM consumer dependency resolution failed"
}

& $mvnw -q -f $consumerPom dependency:list `
    "-DoutputFile=$dependencyList" `
    "-DincludeScope=runtime"
if ($LASTEXITCODE -ne 0) {
    throw "External BOM consumer dependency listing failed"
}

$dependencies = Get-Content -Raw $dependencyList
$requiredDependencies = @(
    "io.github.jacksonhua:starter-web:jar:0.1.0-SNAPSHOT",
    "io.github.jacksonhua:common-web:jar:0.1.0-SNAPSHOT",
    "io.github.jacksonhua:common-exception:jar:0.1.0-SNAPSHOT",
    "org.springframework.boot:spring-boot:jar:2.7.18"
)

foreach ($dependency in $requiredDependencies) {
    if (-not $dependencies.Contains($dependency)) {
        throw "External consumer is missing: $dependency"
    }
}

Write-Output "External BOM consumer dependency resolution passed"
```

- [ ] **Step 6: Document consumption and run instructions**

Create `sample-web/README.md` with:

````markdown
# Sample Web

该示例只通过 `starter-web` 使用框架能力，不直接声明 Spring MVC 依赖。

```powershell
.\mvnw.cmd -pl framework/java-legacy-samples/sample-web -am install -DskipTests
.\mvnw.cmd -f framework/java-legacy-samples/sample-web/pom.xml spring-boot:run
```

```powershell
Invoke-RestMethod http://127.0.0.1:8080/api/health
```

STANDARD 模式默认启用。把 `java-legacy.web.response.mode` 设置为 `FIXED_200` 或 `OFF` 可切换行为。
````

Add the same start and health-check commands to root `README.md`.

In `docs/CONTRACTS.md`, record that `sample-web` and the external fixture consume `starter-web` through the BOM.

- [ ] **Step 7: Complete project state**

In `progress/data/progress.json`:

- Set `M1-04`, `M1-05`, `M1-06`, and `M1-07` to `done`.
- Use `updatedAt: "2026-12-14"`.
- Set project status to `phase1-complete`.
- Set status label to `第一条垂直切片完成`.
- Set summary to state that common-exception, common-web, starter-web, sample-web, and external consumption are verified on Java 8.
- Keep M2+ tasks `todo`.

Replace `TODO.md` with only future work:

```markdown
# TODO - 下一步

> Phase 1 已完成。进入 Phase 2 前恢复人工批准门禁。

## 等待人工决定

- [ ] 批准 Phase 1 结果并确认 Phase 2 的 Starter 扩展范围。
- [ ] 确认后台进度面板继续运行还是停止。
```

- [ ] **Step 8: Run full acceptance**

Run:

```powershell
.\scripts\verify-maven-model.ps1
.\scripts\verify-phase0.ps1
node .\progress\audit.mjs 390 844
node .\progress\audit.mjs 1440 1000
```

Expected: all exit with code 0; external consumer proves `starter-web`, Common modules, and Spring Boot `2.7.18`.

- [ ] **Step 9: Commit**

```powershell
git add README.md TODO.md docs/CONTRACTS.md progress/data/progress.json framework/java-legacy-samples/sample-web scripts/fixtures/consumer-smoke/pom.xml scripts/verify-consumer.ps1
git commit -m "test: verify phase 1 response contract"
```
