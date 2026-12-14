$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
$manifestPath = Join-Path $root "docs/bilingual-docs.json"
$manifest = Get-Content -Raw $manifestPath | ConvertFrom-Json
$pairs = @($manifest.pairs)

if ($pairs.Count -eq 0) {
    throw "Bilingual documentation manifest is empty"
}

foreach ($pair in $pairs) {
    $sourcePath = Join-Path $root $pair.source
    $chinesePath = Join-Path $root $pair.chinese

    if (-not (Test-Path -LiteralPath $sourcePath)) {
        throw "Missing bilingual source: $($pair.source)"
    }
    if (-not (Test-Path -LiteralPath $chinesePath)) {
        throw "Missing Chinese document: $($pair.chinese)"
    }
    if ((Get-Item -LiteralPath $sourcePath).Length -eq 0) {
        throw "Bilingual source is empty: $($pair.source)"
    }
    if ((Get-Item -LiteralPath $chinesePath).Length -eq 0) {
        throw "Chinese document is empty: $($pair.chinese)"
    }
}

$baseSha = $env:BILINGUAL_BASE_SHA
if ($baseSha -and $baseSha -notmatch '^0+$') {
    & git cat-file -e "$baseSha^{commit}" 2>$null
    if ($LASTEXITCODE -ne 0) {
        throw "BILINGUAL_BASE_SHA is not available: $baseSha"
    }

    $changedFiles = @(& git diff --name-only "$baseSha..HEAD")
    if ($LASTEXITCODE -ne 0) {
        throw "Could not compare bilingual changes against $baseSha"
    }

    foreach ($pair in $pairs) {
        $sourceChanged = $changedFiles -contains $pair.source
        $chineseChanged = $changedFiles -contains $pair.chinese
        if ($sourceChanged -ne $chineseChanged) {
            throw "Bilingual pair changed on one side only: $($pair.source)"
        }
    }
}

Write-Output "Bilingual documentation verification passed"
