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
