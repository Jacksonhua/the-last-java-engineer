$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
$isWindowsPlatform = [System.Environment]::OSVersion.Platform -eq [System.PlatformID]::Win32NT
$mvnwName = if ($isWindowsPlatform) { "mvnw.cmd" } else { "mvnw" }
$mvnw = Join-Path $root $mvnwName
$consumerPom = Join-Path $root "scripts/fixtures/consumer-smoke/pom.xml"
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
