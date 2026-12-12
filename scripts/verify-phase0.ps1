$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
$isWindowsPlatform = [System.Environment]::OSVersion.Platform -eq [System.PlatformID]::Win32NT
$mvnwName = if ($isWindowsPlatform) { "mvnw.cmd" } else { "mvnw" }
$mvnw = Join-Path $root $mvnwName

$javac = Get-Command javac -ErrorAction SilentlyContinue
$javacName = if ($isWindowsPlatform) { Join-Path "bin" "javac.exe" } else { Join-Path "bin" "javac" }
$javacHome = if ($javac) { Split-Path -Parent (Split-Path -Parent $javac.Source) } else { $null }
$fallbackJdkHome = if ($isWindowsPlatform) { "C:\Program Files\Java\jdk-1.8" } else { $null }
$jdkCandidates = @(
    $env:JAVA_HOME,
    [System.Environment]::GetEnvironmentVariable("JAVA_HOME", "Machine"),
    $javacHome,
    $fallbackJdkHome
)

$jdkHome = $jdkCandidates | Where-Object { $_ -and (Test-Path (Join-Path $_ $javacName)) } | Select-Object -First 1
if (-not $jdkHome) {
    throw "A Java 8 JDK is required; set JAVA_HOME before running Phase 0 acceptance"
}
$env:JAVA_HOME = $jdkHome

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
