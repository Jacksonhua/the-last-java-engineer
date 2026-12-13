$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
$isWindowsPlatform = [System.Environment]::OSVersion.Platform -eq [System.PlatformID]::Win32NT
$mvnwName = if ($isWindowsPlatform) { "mvnw.cmd" } else { "mvnw" }
$mvnw = Join-Path $root $mvnwName
$targetDirectory = Join-Path $root "target/model-verification"
$effectivePom = Join-Path $targetDirectory "parent-effective-pom.xml"
New-Item -ItemType Directory -Force -Path $targetDirectory | Out-Null

& $mvnw -q `
    -f (Join-Path $root "framework/java-legacy-parent/pom.xml") `
    help:effective-pom "-Doutput=$effectivePom"

if ($LASTEXITCODE -ne 0) {
    throw "Maven effective-POM generation failed"
}

$dependenciesPomText = Get-Content -Raw (Join-Path $root "framework/java-legacy-dependencies/pom.xml")
$commonExceptionPomPath = Join-Path $root "framework/java-legacy-common/common-exception/pom.xml"
$commonWebPomPath = Join-Path $root "framework/java-legacy-common/common-web/pom.xml"
$starterWebPomPath = Join-Path $root "framework/java-legacy-starters/starter-web/pom.xml"
$autoConfigurationImportsPath = Join-Path $root `
    "framework/java-legacy-starters/starter-web/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports"
$commonExceptionPomText = Get-Content -Raw $commonExceptionPomPath
$commonWebPomText = Get-Content -Raw $commonWebPomPath
$starterWebPomText = Get-Content -Raw $starterWebPomPath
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

foreach ($requiredValue in $requiredBomValues) {
    if (-not $dependenciesPomText.Contains($requiredValue)) {
        throw "Dependencies POM is missing: $requiredValue"
    }
}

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

$pomText = Get-Content -Raw $effectivePom
$requiredEffectiveValues = @(
    "<maven.compiler.source>1.8</maven.compiler.source>",
    "<maven.compiler.target>1.8</maven.compiler.target>"
)

foreach ($requiredValue in $requiredEffectiveValues) {
    if (-not $pomText.Contains($requiredValue)) {
        throw "Effective POM is missing: $requiredValue"
    }
}

$starterWebPattern = '(?s)<dependency>\s*<groupId>org\.springframework\.boot</groupId>\s*<artifactId>spring-boot-starter-web</artifactId>\s*<version>2\.7\.18</version>\s*</dependency>'
if (-not [regex]::IsMatch($pomText, $starterWebPattern)) {
    throw "Effective POM is missing a managed spring-boot-starter-web dependency"
}

if (Test-Path (Join-Path $root "framework/java-legacy-bom")) {
    throw "java-legacy-bom must not exist"
}

Write-Output "Maven model verification passed"
