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

$rawBomText = Get-Content -Raw (Join-Path $root "framework/java-legacy-dependencies/pom.xml")
$requiredBomValues = @(
    "<artifactId>spring-boot-dependencies</artifactId>",
    '<version>${spring-boot.version}</version>',
    "<spring-boot.version>2.7.18</spring-boot.version>",
    "<scope>import</scope>"
)

foreach ($requiredValue in $requiredBomValues) {
    if (-not $rawBomText.Contains($requiredValue)) {
        throw "Dependencies POM is missing: $requiredValue"
    }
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
