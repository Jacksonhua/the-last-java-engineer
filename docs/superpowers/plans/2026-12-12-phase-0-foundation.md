# Phase 0 Foundation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a Maven foundation that compiles with Java 8, installs locally, and starts a minimal Spring Boot sample.

**Architecture:** A thin root aggregator builds a separate `framework` reactor. `java-legacy-dependencies` is the standalone BOM, `java-legacy-parent` inherits it and owns build rules, and `sample-web` inherits the Parent while a separate consumer fixture verifies that external projects can import the BOM.

**Tech Stack:** Java 8, Spring Boot 2.7.18, Maven 3.9.9 via Maven Wrapper, JUnit 5, GitHub Actions.

## Global Constraints

- Java baseline is exactly Java 8.
- Spring Boot baseline is exactly `2.7.18`.
- Maven groupId is exactly `io.github.jacksonhua`.
- Java root package is exactly `io.github.jacksonhua.lastjava`.
- Initial Maven version is exactly `0.1.0-SNAPSHOT`.
- The root POM is a thin aggregator; it does not own dependency or plugin management.
- `java-legacy-dependencies` is a standalone, independently importable BOM.
- `java-legacy-parent` inherits `java-legacy-dependencies`.
- No `java-legacy-bom` artifact is created.
- Phase 0 does not create `common-core`, Common modules, or Starter modules.
- Phase 0 does not configure Maven Central credentials, signing, or publishing.
- CI must run on a real Java 8 runtime.
- Documentation remains Chinese-first; code, package names, and configuration keys remain English.

### Task 1: Maven Wrapper and Aggregators

**Files:**
- Create: `.mvn/wrapper/maven-wrapper.properties`
- Create: `mvnw`
- Create: `mvnw.cmd`
- Create: `pom.xml`
- Create: `framework/pom.xml`

**Interfaces:**
- Consumes: repository baseline commit on branch `phase-0-foundation`.
- Produces: root Maven entrypoint `.\mvnw.cmd`; Framework reactor at `framework/pom.xml`.

- [ ] **Step 1: Generate the Maven Wrapper**

Download Maven 3.9.9 into `$env:TEMP`, then run:

```powershell
& "$mavenHome\bin\mvn.cmd" -N org.apache.maven.plugins:maven-wrapper-plugin:3.3.2:wrapper "-Dmaven=3.9.9"
```

The generated `.mvn/wrapper/maven-wrapper.properties` must contain a `distributionUrl` for Maven `3.9.9`.

- [ ] **Step 2: Run the wrapper before creating project POMs**

Run:

```powershell
.\mvnw.cmd -version
```

Expected: command fails because no project POM exists, proving the wrapper itself was found.

- [ ] **Step 3: Create the root aggregator**

Create `pom.xml`:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>io.github.jacksonhua</groupId>
    <artifactId>the-last-java-engineer</artifactId>
    <version>0.1.0-SNAPSHOT</version>
    <packaging>pom</packaging>

    <name>The Last Java Engineer</name>

    <modules>
        <module>framework</module>
    </modules>
</project>
```

- [ ] **Step 4: Create the Framework reactor**

Create `framework/pom.xml`:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>io.github.jacksonhua</groupId>
    <artifactId>java-legacy-framework</artifactId>
    <version>0.1.0-SNAPSHOT</version>
    <packaging>pom</packaging>

    <name>Java Legacy Framework</name>
</project>
```

- [ ] **Step 5: Verify both aggregators**

Run:

```powershell
.\mvnw.cmd -q -N validate
.\mvnw.cmd -q -f framework\pom.xml validate
```

Expected: both commands exit with code 0.

- [ ] **Step 6: Commit**

```powershell
git add .mvn mvnw mvnw.cmd pom.xml framework\pom.xml
git commit -m "build: add maven wrapper and aggregators"
```

### Task 2: Dependencies BOM and Parent

**Files:**
- Create: `framework/java-legacy-dependencies/pom.xml`
- Create: `framework/java-legacy-parent/pom.xml`
- Create: `scripts/verify-maven-model.ps1`
- Modify: `framework/pom.xml`

**Interfaces:**
- Consumes: Maven Wrapper and `framework` reactor from Task 1.
- Produces: BOM coordinates `io.github.jacksonhua:java-legacy-dependencies:0.1.0-SNAPSHOT`.
- Produces: Parent coordinates `io.github.jacksonhua:java-legacy-parent:0.1.0-SNAPSHOT`.

- [ ] **Step 1: Add a failing Maven-model verification**

Create `scripts/verify-maven-model.ps1`:

```powershell
$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
$targetDirectory = Join-Path $root "target/model-verification"
$effectivePom = Join-Path $targetDirectory "parent-effective-pom.xml"
New-Item -ItemType Directory -Force -Path $targetDirectory | Out-Null

& (Join-Path $root "mvnw.cmd") -q `
    -f (Join-Path $root "framework/java-legacy-parent/pom.xml") `
    help:effective-pom "-Doutput=$effectivePom"

if ($LASTEXITCODE -ne 0) {
    throw "Maven effective-POM generation failed"
}

$pomText = Get-Content -Raw $effectivePom
$requiredValues = @(
    "<artifactId>spring-boot-dependencies</artifactId>",
    "<version>2.7.18</version>",
    "<maven.compiler.source>1.8</maven.compiler.source>",
    "<maven.compiler.target>1.8</maven.compiler.target>"
)

foreach ($requiredValue in $requiredValues) {
    if (-not $pomText.Contains($requiredValue)) {
        throw "Effective POM is missing: $requiredValue"
    }
}

if (Test-Path (Join-Path $root "framework/java-legacy-bom")) {
    throw "java-legacy-bom must not exist"
}

Write-Output "Maven model verification passed"
```

- [ ] **Step 2: Run the check and verify RED**

Run:

```powershell
.\scripts\verify-maven-model.ps1
```

Expected: FAIL because `framework/java-legacy-parent/pom.xml` does not exist.

- [ ] **Step 3: Create the standalone BOM**

Create `framework/java-legacy-dependencies/pom.xml`:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>io.github.jacksonhua</groupId>
    <artifactId>java-legacy-dependencies</artifactId>
    <version>0.1.0-SNAPSHOT</version>
    <packaging>pom</packaging>

    <name>Java Legacy Dependencies</name>

    <properties>
        <spring-boot.version>2.7.18</spring-boot.version>
        <java-legacy.version>0.1.0-SNAPSHOT</java-legacy.version>
    </properties>

    <dependencyManagement>
        <dependencies>
            <dependency>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-dependencies</artifactId>
                <version>${spring-boot.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>
        </dependencies>
    </dependencyManagement>
</project>
```

- [ ] **Step 4: Create the Parent**

Create `framework/java-legacy-parent/pom.xml`:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>io.github.jacksonhua</groupId>
        <artifactId>java-legacy-dependencies</artifactId>
        <version>0.1.0-SNAPSHOT</version>
        <relativePath>../java-legacy-dependencies/pom.xml</relativePath>
    </parent>

    <artifactId>java-legacy-parent</artifactId>
    <packaging>pom</packaging>

    <name>Java Legacy Parent</name>

    <properties>
        <java.version>1.8</java.version>
        <maven.compiler.source>1.8</maven.compiler.source>
        <maven.compiler.target>1.8</maven.compiler.target>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
        <project.reporting.outputEncoding>UTF-8</project.reporting.outputEncoding>
        <maven.compiler.parameters>true</maven.compiler.parameters>
    </properties>

    <build>
        <pluginManagement>
            <plugins>
                <plugin>
                    <groupId>org.springframework.boot</groupId>
                    <artifactId>spring-boot-maven-plugin</artifactId>
                    <version>${spring-boot.version}</version>
                </plugin>
                <plugin>
                    <groupId>org.apache.maven.plugins</groupId>
                    <artifactId>maven-compiler-plugin</artifactId>
                    <version>3.13.0</version>
                </plugin>
                <plugin>
                    <groupId>org.apache.maven.plugins</groupId>
                    <artifactId>maven-surefire-plugin</artifactId>
                    <version>3.2.5</version>
                </plugin>
            </plugins>
        </pluginManagement>
        <plugins>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-enforcer-plugin</artifactId>
                <version>3.5.0</version>
                <executions>
                    <execution>
                        <id>enforce-baseline</id>
                        <goals>
                            <goal>enforce</goal>
                        </goals>
                        <configuration>
                            <rules>
                                <requireJavaVersion>
                                    <version>[1.8,9)</version>
                                </requireJavaVersion>
                                <requireMavenVersion>
                                    <version>[3.8.0,)</version>
                                </requireMavenVersion>
                            </rules>
                        </configuration>
                    </execution>
                </executions>
            </plugin>
        </plugins>
    </build>
</project>
```

- [ ] **Step 5: Add both modules to the Framework reactor**

Replace `framework/pom.xml` modules with:

```xml
    <modules>
        <module>java-legacy-dependencies</module>
        <module>java-legacy-parent</module>
    </modules>
```

- [ ] **Step 6: Verify GREEN**

Run:

```powershell
.\scripts\verify-maven-model.ps1
.\mvnw.cmd -B clean verify
```

Expected: model verification prints `Maven model verification passed`; the reactor build succeeds on Java 8.

- [ ] **Step 7: Commit**

```powershell
git add framework/pom.xml framework/java-legacy-dependencies framework/java-legacy-parent scripts/verify-maven-model.ps1
git commit -m "build: add dependencies bom and parent"
```

### Task 3: Minimal Sample Web

**Files:**
- Create: `framework/java-legacy-samples/pom.xml`
- Create: `framework/java-legacy-samples/sample-web/pom.xml`
- Create: `framework/java-legacy-samples/sample-web/src/main/java/io/github/jacksonhua/lastjava/sample/web/SampleWebApplication.java`
- Create: `framework/java-legacy-samples/sample-web/src/main/java/io/github/jacksonhua/lastjava/sample/web/HealthController.java`
- Create: `framework/java-legacy-samples/sample-web/src/main/resources/application.properties`
- Create: `framework/java-legacy-samples/sample-web/src/test/java/io/github/jacksonhua/lastjava/sample/web/HealthControllerTest.java`
- Create: `scripts/fixtures/consumer-smoke/pom.xml`
- Create: `scripts/verify-consumer.ps1`
- Modify: `framework/pom.xml`

**Interfaces:**
- Consumes: BOM and Parent from Task 2.
- Produces: executable Spring Boot module `io.github.jacksonhua:java-legacy-sample-web:0.1.0-SNAPSHOT`.
- Produces: external consumer fixture that imports only `java-legacy-dependencies`.

- [ ] **Step 1: Create the sample module build files**

Create `framework/java-legacy-samples/pom.xml`:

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

    <artifactId>java-legacy-samples</artifactId>
    <packaging>pom</packaging>

    <name>Java Legacy Samples</name>

    <modules>
        <module>sample-web</module>
    </modules>
</project>
```

Create `framework/java-legacy-samples/sample-web/pom.xml`:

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

    <artifactId>java-legacy-sample-web</artifactId>
    <packaging>jar</packaging>

    <name>Java Legacy Sample Web</name>

    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
                <executions>
                    <execution>
                        <goals>
                            <goal>repackage</goal>
                        </goals>
                    </execution>
                </executions>
            </plugin>
        </plugins>
    </build>
</project>
```

- [ ] **Step 2: Add the application and endpoint**

Create `SampleWebApplication.java`:

```java
package io.github.jacksonhua.lastjava.sample.web;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class SampleWebApplication {

    public static void main(String[] args) {
        SpringApplication.run(SampleWebApplication.class, args);
    }
}
```

Create `HealthController.java`:

```java
package io.github.jacksonhua.lastjava.sample.web;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    @GetMapping
    public Map<String, Object> health() {
        Map<String, Object> response = new LinkedHashMap<String, Object>();
        response.put("status", "UP");
        response.put("service", "java-legacy-sample-web");
        response.put("baseline", "Java 8 / Spring Boot 2.7.18");
        return response;
    }
}
```

Create `application.properties`:

```properties
spring.application.name=java-legacy-sample-web
```

- [ ] **Step 3: Add an HTTP integration test**

Create `HealthControllerTest.java`:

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
    void healthEndpointReturnsUp() {
        ResponseEntity<Map> response = restTemplate.getForEntity("/api/health", Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo("UP");
        assertThat(response.getBody().get("service")).isEqualTo("java-legacy-sample-web");
    }
}
```

- [ ] **Step 4: Add the sample to the Framework reactor**

Add `java-legacy-samples` after the Parent module in `framework/pom.xml`.

- [ ] **Step 5: Create the external BOM consumer fixture**

Create `scripts/fixtures/consumer-smoke/pom.xml`:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>io.github.jacksonhua.smoke</groupId>
    <artifactId>consumer-smoke</artifactId>
    <version>0.1.0-SNAPSHOT</version>
    <packaging>pom</packaging>

    <dependencyManagement>
        <dependencies>
            <dependency>
                <groupId>io.github.jacksonhua</groupId>
                <artifactId>java-legacy-dependencies</artifactId>
                <version>0.1.0-SNAPSHOT</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>
        </dependencies>
    </dependencyManagement>

    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
    </dependencies>
</project>
```

Create `scripts/verify-consumer.ps1`:

```powershell
$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
$mvnw = Join-Path $root "mvnw.cmd"
$consumerPom = Join-Path $root "scripts/fixtures/consumer-smoke/pom.xml"

& $mvnw -q -N install
if ($LASTEXITCODE -ne 0) {
    throw "Root install failed"
}

& $mvnw -q -f (Join-Path $root "framework/java-legacy-dependencies/pom.xml") install
if ($LASTEXITCODE -ne 0) {
    throw "BOM install failed"
}

& $mvnw -q -f $consumerPom dependency:resolve
if ($LASTEXITCODE -ne 0) {
    throw "External BOM consumer dependency resolution failed"
}

Write-Output "External BOM consumer dependency resolution passed"
```

- [ ] **Step 6: Verify build, install, test, and consumer**

Run:

```powershell
.\mvnw.cmd -B clean verify
.\scripts\verify-consumer.ps1
```

Expected: the reactor succeeds, the HTTP integration test passes, and the consumer prints `External BOM consumer dependency resolution passed`.

- [ ] **Step 7: Commit**

```powershell
git add framework/pom.xml framework/java-legacy-samples scripts/fixtures scripts/verify-consumer.ps1
git commit -m "feat: add minimal spring boot sample"
```

### Task 4: CI and Phase 0 Acceptance

**Files:**
- Create: `.github/workflows/ci.yml`
- Create: `scripts/verify-phase0.ps1`
- Modify: `scripts/verify-maven-model.ps1`
- Modify: `scripts/verify-consumer.ps1`
- Modify: `README.md`
- Modify: `progress/data/progress.json`

**Interfaces:**
- Consumes: Wrapper, BOM, Parent, and Sample from Tasks 1-3.
- Produces: repeatable local and GitHub Actions Phase 0 verification.
- Produces: truthful task status in the progress dashboard.

- [ ] **Step 1: Add the local acceptance script**

Create `scripts/verify-phase0.ps1`:

```powershell
$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
$mvnwName = if ($env:OS -eq "Windows_NT") { "mvnw.cmd" } else { "mvnw" }
$mvnw = Join-Path $root $mvnwName

$javac = Get-Command javac -ErrorAction SilentlyContinue
if (-not $env:JAVA_HOME -or -not (Test-Path (Join-Path $env:JAVA_HOME "bin/javac.exe"))) {
    $localJdk8 = "C:\Program Files\Java\jdk-1.8"
    if (Test-Path (Join-Path $localJdk8 "bin/javac.exe")) {
        $env:JAVA_HOME = $localJdk8
    } elseif (-not $javac) {
        throw "A Java 8 JDK is required; set JAVA_HOME before running Phase 0 acceptance"
    }
}

& (Join-Path $root "scripts/verify-maven-model.ps1")
if ($LASTEXITCODE -ne 0) {
    throw "Maven model verification failed"
}

& $mvnw -B clean verify
if ($LASTEXITCODE -ne 0) {
    throw "clean verify failed"
}

& $mvnw -B install
if ($LASTEXITCODE -ne 0) {
    throw "install failed"
}

& (Join-Path $root "scripts/verify-consumer.ps1")
if ($LASTEXITCODE -ne 0) {
    throw "consumer verification failed"
}

Write-Output "Phase 0 acceptance passed"
```

Also update `scripts/verify-maven-model.ps1` and `scripts/verify-consumer.ps1` so they choose `mvnw.cmd` on Windows and `mvnw` on other operating systems.

- [ ] **Step 2: Add GitHub Actions**

Create `.github/workflows/ci.yml`:

```yaml
name: CI

on:
  push:
  pull_request:

jobs:
  java8-build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: "8"
          cache: maven
      - name: Verify Maven model
        run: pwsh -File ./scripts/verify-maven-model.ps1
      - name: Verify
        run: ./mvnw -B clean verify
      - name: Install
        run: ./mvnw -B install
      - name: Verify external BOM consumer
        run: pwsh -File ./scripts/verify-consumer.ps1
```

- [ ] **Step 3: Document local commands**

Add to `README.md`:

````markdown
## 构建

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-1.8'
.\mvnw.cmd -version
.\mvnw.cmd clean verify
.\mvnw.cmd install
.\scripts\verify-phase0.ps1
```

Phase 0 只在本地验证构建和安装，不发布 Maven Central。
````

- [ ] **Step 4: Update progress JSON truthfully**

Set `M0-03` through `M0-08` to `status: "done"`. Keep M1 and later milestones as `todo`.
Update the project status to `foundation-ready`, the status label to `工程底座完成`, and replace the summary with an accurate statement that Phase 0 is complete and the next step is the first vertical slice.

- [ ] **Step 5: Run final acceptance**

Run:

```powershell
.\scripts\verify-phase0.ps1
node .\progress\audit.mjs 390 844
node .\progress\audit.mjs 1440 1000
```

Expected: Phase 0 prints `Phase 0 acceptance passed`; both dashboard audits exit with code 0.

- [ ] **Step 6: Commit**

```powershell
git add .github README.md scripts/verify-phase0.ps1 progress/data/progress.json
git commit -m "ci: verify phase 0 foundation"
```
