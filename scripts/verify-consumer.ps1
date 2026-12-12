$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
$isWindowsPlatform = [System.Environment]::OSVersion.Platform -eq [System.PlatformID]::Win32NT
$mvnwName = if ($isWindowsPlatform) { "mvnw.cmd" } else { "mvnw" }
$mvnw = Join-Path $root $mvnwName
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
