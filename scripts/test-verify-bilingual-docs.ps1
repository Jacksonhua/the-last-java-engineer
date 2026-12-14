$ErrorActionPreference = "Stop"

$verifierPath = Join-Path $PSScriptRoot "verify-bilingual-docs.ps1"
if (-not (Test-Path -LiteralPath $verifierPath)) {
    throw "Missing bilingual documentation verifier: $verifierPath"
}

function Assert-CaseSensitivePathComparison {
    if (@("context.md") -ccontains "CONTEXT.md") {
        throw "Expected ordinal path comparison to reject a case variant"
    }
    if (-not (@("CONTEXT.md") -ccontains "CONTEXT.md")) {
        throw "Expected ordinal path comparison to match the exact path"
    }
}

function Assert-VerifierUsesCaseSensitivePathChecks {
    $verifierSource = Get-Content -Raw -LiteralPath $verifierPath
    $caseInsensitivePathChecks = [regex]::Matches(
        $verifierSource,
        '\$changedFiles\s+-contains\s+\$pair\.(?:source|chinese)'
    )
    if ($caseInsensitivePathChecks.Count -ne 0) {
        throw "Expected bilingual path checks to avoid case-insensitive -contains"
    }

    $ordinalPathChecks = [regex]::Matches(
        $verifierSource,
        '\$changedFiles\s+-ccontains\s+\$pair\.(?:source|chinese)'
    )
    if ($ordinalPathChecks.Count -ne 2) {
        throw "Expected both bilingual path checks to use -ccontains"
    }
}

$tempBase = [System.IO.Path]::GetFullPath([System.IO.Path]::GetTempPath())
$tempRoot = Join-Path $tempBase ("verify-bilingual-docs-" + [Guid]::NewGuid().ToString("N"))
$previousBaseSha = $env:BILINGUAL_BASE_SHA

function Invoke-Git {
    param(
        [Parameter(Mandatory)]
        [string]$Repository,
        [Parameter(Mandatory)]
        [string[]]$GitArguments
    )

    $output = @(& git -C $Repository @GitArguments 2>&1)
    if ($LASTEXITCODE -ne 0) {
        throw "git $($GitArguments -join ' ') failed:`n$($output -join [Environment]::NewLine)"
    }
    return $output
}

function Invoke-GitAllowFailure {
    param(
        [Parameter(Mandatory)]
        [string]$Repository,
        [Parameter(Mandatory)]
        [string[]]$GitArguments
    )

    $output = @(& git -C $Repository @GitArguments 2>&1)
    return [pscustomobject]@{
        ExitCode = $LASTEXITCODE
        Output = ($output | ForEach-Object { $_.ToString() }) -join [Environment]::NewLine
    }
}

function Set-TestContent {
    param(
        [Parameter(Mandatory)]
        [string]$Repository,
        [Parameter(Mandatory)]
        [string]$RelativePath,
        [Parameter(Mandatory)]
        [string]$Content
    )

    $path = Join-Path $Repository $RelativePath
    $parent = Split-Path -Parent $path
    New-Item -ItemType Directory -Force -Path $parent | Out-Null
    [System.IO.File]::WriteAllText($path, $Content, [System.Text.UTF8Encoding]::new($false))
}

function New-TestRepository {
    param(
        [Parameter(Mandatory)]
        [string]$Name
    )

    $repository = Join-Path $tempRoot $Name
    New-Item -ItemType Directory -Force -Path (Join-Path $repository "scripts") | Out-Null
    Copy-Item -LiteralPath $verifierPath -Destination (Join-Path $repository "scripts/verify-bilingual-docs.ps1")
    Set-TestContent -Repository $repository -RelativePath "docs/bilingual-docs.json" -Content @'
{
  "pairs": [
    {
      "source": "docs/source.md",
      "chinese": "docs/source.zh-CN.md"
    }
  ]
}
'@
    Set-TestContent -Repository $repository -RelativePath "docs/source.md" -Content "English baseline`n"
    Set-TestContent -Repository $repository -RelativePath "docs/source.zh-CN.md" -Content "Chinese baseline`n"

    Invoke-Git -Repository $repository -GitArguments @("init", "-q") | Out-Null
    Invoke-Git -Repository $repository -GitArguments @("config", "user.name", "Bilingual Test") | Out-Null
    Invoke-Git -Repository $repository -GitArguments @("config", "user.email", "bilingual-test@example.invalid") | Out-Null
    Invoke-Git -Repository $repository -GitArguments @("config", "commit.gpgsign", "false") | Out-Null
    Invoke-Git -Repository $repository -GitArguments @("config", "core.autocrlf", "false") | Out-Null
    Invoke-Git -Repository $repository -GitArguments @("add", ".") | Out-Null
    Invoke-Git -Repository $repository -GitArguments @("commit", "-q", "-m", "baseline") | Out-Null
    $baseSha = @(Invoke-Git -Repository $repository -GitArguments @("rev-parse", "HEAD"))[0].Trim()

    return [pscustomobject]@{
        Path = $repository
        BaseSha = $baseSha
    }
}

function Commit-TestChanges {
    param(
        [Parameter(Mandatory)]
        [string]$Repository,
        [Parameter(Mandatory)]
        [string[]]$Paths,
        [Parameter(Mandatory)]
        [string]$Message
    )

    $addArguments = @("add", "--") + $Paths
    Invoke-Git -Repository $Repository -GitArguments $addArguments | Out-Null
    Invoke-Git -Repository $Repository -GitArguments @("commit", "-q", "-m", $Message) | Out-Null
    $commitSha = @(Invoke-Git -Repository $Repository -GitArguments @("rev-parse", "HEAD"))[0].Trim()
    return $commitSha
}

function Invoke-BilingualVerifier {
    param(
        [Parameter(Mandatory)]
        [string]$Repository,
        [Parameter(Mandatory)]
        [string]$BaseSha
    )

    $env:BILINGUAL_BASE_SHA = $BaseSha
    Push-Location $Repository
    try {
        $output = @(& pwsh -NoProfile -File (Join-Path $Repository "scripts/verify-bilingual-docs.ps1") 2>&1)
        $exitCode = $LASTEXITCODE
    }
    finally {
        Pop-Location
    }

    return [pscustomobject]@{
        ExitCode = $exitCode
        Output = ($output | ForEach-Object { $_.ToString() }) -join [Environment]::NewLine
    }
}

function Assert-OneSidedCommitFails {
    param(
        [Parameter(Mandatory)]
        [pscustomobject]$Result,
        [Parameter(Mandatory)]
        [string]$CommitSha
    )

    if ($Result.ExitCode -eq 0) {
        throw "Expected one-sided bilingual commit to fail: $CommitSha"
    }
    if (-not $Result.Output.Contains($CommitSha)) {
        throw "Expected verifier output to identify commit $CommitSha`n$($Result.Output)"
    }
    if (-not $Result.Output.Contains("docs/source.md") -or
        -not $Result.Output.Contains("docs/source.zh-CN.md")) {
        throw "Expected verifier output to identify the bilingual pair`n$($Result.Output)"
    }
}

try {
    Assert-CaseSensitivePathComparison
    Assert-VerifierUsesCaseSensitivePathChecks
    Write-Output "PASS: Bilingual path comparisons are case-sensitive"

    $repository = New-TestRepository -Name "english-only"
    Set-TestContent -Repository $repository.Path -RelativePath "docs/source.md" -Content "English changed`n"
    $englishCommit = Commit-TestChanges -Repository $repository.Path -Paths @("docs/source.md") -Message "english only"
    $result = Invoke-BilingualVerifier -Repository $repository.Path -BaseSha $repository.BaseSha
    Assert-OneSidedCommitFails -Result $result -CommitSha $englishCommit
    Write-Output "PASS: English-only commit rejected"

    $repository = New-TestRepository -Name "chinese-only"
    Set-TestContent -Repository $repository.Path -RelativePath "docs/source.zh-CN.md" -Content "Chinese changed`n"
    $chineseCommit = Commit-TestChanges -Repository $repository.Path -Paths @("docs/source.zh-CN.md") -Message "chinese only"
    $result = Invoke-BilingualVerifier -Repository $repository.Path -BaseSha $repository.BaseSha
    Assert-OneSidedCommitFails -Result $result -CommitSha $chineseCommit
    Write-Output "PASS: Chinese-only commit rejected"

    $repository = New-TestRepository -Name "split-across-commits"
    Set-TestContent -Repository $repository.Path -RelativePath "docs/source.md" -Content "English changed`n"
    $englishCommit = Commit-TestChanges -Repository $repository.Path -Paths @("docs/source.md") -Message "english only"
    Set-TestContent -Repository $repository.Path -RelativePath "docs/source.zh-CN.md" -Content "Chinese changed`n"
    Commit-TestChanges -Repository $repository.Path -Paths @("docs/source.zh-CN.md") -Message "chinese only" | Out-Null
    $result = Invoke-BilingualVerifier -Repository $repository.Path -BaseSha $repository.BaseSha
    Assert-OneSidedCommitFails -Result $result -CommitSha $englishCommit
    Write-Output "PASS: Split bilingual changes across commits rejected"

    $repository = New-TestRepository -Name "both-in-one-commit"
    Set-TestContent -Repository $repository.Path -RelativePath "docs/source.md" -Content "English changed`n"
    Set-TestContent -Repository $repository.Path -RelativePath "docs/source.zh-CN.md" -Content "Chinese changed`n"
    Commit-TestChanges -Repository $repository.Path -Paths @("docs/source.md", "docs/source.zh-CN.md") -Message "both changed" | Out-Null
    $result = Invoke-BilingualVerifier -Repository $repository.Path -BaseSha $repository.BaseSha
    if ($result.ExitCode -ne 0) {
        throw "Expected paired bilingual change to pass`n$($result.Output)"
    }
    if (-not $result.Output.Contains("Bilingual documentation verification passed")) {
        throw "Expected bilingual verification success output`n$($result.Output)"
    }
    Write-Output "PASS: Both files changed in one commit accepted"

    $repository = New-TestRepository -Name "merge-resolution"
    Invoke-Git -Repository $repository.Path -GitArguments @("switch", "-c", "first-parent") | Out-Null
    Set-TestContent -Repository $repository.Path -RelativePath "docs/source.md" -Content "English first parent`n"
    Set-TestContent -Repository $repository.Path -RelativePath "docs/source.zh-CN.md" -Content "Chinese first parent`n"
    $firstParentCommit = Commit-TestChanges -Repository $repository.Path -Paths @(
        "docs/source.md",
        "docs/source.zh-CN.md"
    ) -Message "first parent changes"

    Invoke-Git -Repository $repository.Path -GitArguments @("switch", "-c", "second-parent", $repository.BaseSha) | Out-Null
    Set-TestContent -Repository $repository.Path -RelativePath "docs/source.md" -Content "English second parent`n"
    Set-TestContent -Repository $repository.Path -RelativePath "docs/source.zh-CN.md" -Content "Chinese second parent`n"
    $secondParentCommit = Commit-TestChanges -Repository $repository.Path -Paths @(
        "docs/source.md",
        "docs/source.zh-CN.md"
    ) -Message "second parent changes"

    Invoke-Git -Repository $repository.Path -GitArguments @("switch", "first-parent") | Out-Null
    $mergeResult = Invoke-GitAllowFailure -Repository $repository.Path -GitArguments @(
        "merge",
        "--no-ff",
        "second-parent",
        "-m",
        "merge divergent changes"
    )
    if ($mergeResult.ExitCode -eq 0) {
        throw "Expected divergent bilingual branches to conflict`n$($mergeResult.Output)"
    }

    $unmergedPaths = @(Invoke-Git -Repository $repository.Path -GitArguments @(
        "diff",
        "--name-only",
        "--diff-filter=U"
    ))
    if ($unmergedPaths.Count -ne 2 -or
        -not $unmergedPaths.Contains("docs/source.md") -or
        -not $unmergedPaths.Contains("docs/source.zh-CN.md")) {
        throw "Expected both bilingual files to conflict`n$($mergeResult.Output)"
    }

    Invoke-Git -Repository $repository.Path -GitArguments @(
        "checkout",
        "--ours",
        "--",
        "docs/source.md"
    ) | Out-Null
    Invoke-Git -Repository $repository.Path -GitArguments @(
        "checkout",
        "--theirs",
        "--",
        "docs/source.zh-CN.md"
    ) | Out-Null
    $mergeCommit = Commit-TestChanges -Repository $repository.Path -Paths @(
        "docs/source.md",
        "docs/source.zh-CN.md"
    ) -Message "resolve bilingual conflict from mixed parents"

    $mergeParents = @(Invoke-Git -Repository $repository.Path -GitArguments @(
        "rev-list",
        "--parents",
        "-n",
        "1",
        $mergeCommit
    ))[0] -split '\s+'
    if ($mergeParents.Count -ne 3 -or
        $mergeParents[0] -ne $mergeCommit -or
        $mergeParents[1] -ne $firstParentCommit -or
        $mergeParents[2] -ne $secondParentCommit) {
        throw "Expected merge commit $mergeCommit to have first parent $firstParentCommit and second parent $secondParentCommit"
    }

    $result = Invoke-BilingualVerifier -Repository $repository.Path -BaseSha $repository.BaseSha
    Assert-OneSidedCommitFails -Result $result -CommitSha $mergeCommit
    Write-Output "PASS: Mixed-parent merge resolution rejected"
    Write-Output "Bilingual documentation verifier tests passed"
}
finally {
    if ($null -eq $previousBaseSha) {
        Remove-Item Env:BILINGUAL_BASE_SHA -ErrorAction SilentlyContinue
    }
    else {
        $env:BILINGUAL_BASE_SHA = $previousBaseSha
    }

    if (Test-Path -LiteralPath $tempRoot) {
        $resolvedTempRoot = [System.IO.Path]::GetFullPath($tempRoot)
        if (-not $resolvedTempRoot.StartsWith($tempBase, [System.StringComparison]::OrdinalIgnoreCase)) {
            throw "Refusing to remove unexpected test path: $resolvedTempRoot"
        }
        Remove-Item -LiteralPath $resolvedTempRoot -Recurse -Force
    }
}
