# Bilingual Documentation and Model Governance Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Require one fixed subagent model and enforce synchronized Chinese copies for every complete English user-facing document.

**Architecture:** Keep the existing English files as canonical sources, add `.zh-CN.md` copies beside them, register each pair in a JSON manifest, and enforce existence plus same-change synchronization in CI.

**Tech Stack:** Markdown, JSON, PowerShell, GitHub Actions.

## Global Constraints

- Every implementation, fix, task-review, and final-review subagent uses exactly `deepseek-v4.1-flash`.
- Chinese-language user documentation is mandatory for complete English documents.
- Chinese copy naming is `<source>.zh-CN.md`.
- The English and Chinese versions must change in the same commit.
- Chinese-primary documents do not need an English copy unless one is explicitly created.
- `docs/bilingual-docs.json` is the canonical pair registry.
- CI only accepts a pair change when both files changed.
- No production Java behavior changes in this task.
- Phase 2 remains blocked by the human gate after this documentation task.

### Task 1: Add Bilingual and Model Governance

**Files:**
- Modify: `docs/AI-WORKFLOW.md`
- Modify: `CONTRIBUTING.md`
- Modify: `docs/README.md`
- Modify: `README.md`
- Modify: `docs/adr/README.md`
- Modify: `.github/workflows/ci.yml`
- Modify: `CONTEXT.md`
- Modify: all `docs/adr/0001-...` through `docs/adr/0008-...` English files
- Create: `CONTEXT.zh-CN.md`
- Create: `docs/adr/0001-dependencies-as-public-bom.zh-CN.md`
- Create: `docs/adr/0002-local-verification-before-central.zh-CN.md`
- Create: `docs/adr/0003-vertical-slices-before-breadth.zh-CN.md`
- Create: `docs/adr/0004-http-semantics-with-optional-envelope.zh-CN.md`
- Create: `docs/adr/0005-error-vocabulary-is-user-owned.zh-CN.md`
- Create: `docs/adr/0006-trusted-trace-context.zh-CN.md`
- Create: `docs/adr/0007-apache-license-2.zh-CN.md`
- Create: `docs/adr/0008-human-gated-task-branches.zh-CN.md`
- Create: `docs/bilingual-docs.json`
- Create: `scripts/verify-bilingual-docs.ps1`

**Interfaces:**
- Consumes: existing English `CONTEXT.md` and ADR files.
- Produces: required Chinese equivalents with the same normative meaning.
- Produces: pair registry consumed by local and CI verification.
- Produces: `BILINGUAL_BASE_SHA`-aware synchronization check.
- Produces: fixed model rule for all future subagents.

- [ ] **Step 1: Add the model policy**

Add to `docs/AI-WORKFLOW.md` after the goals section:

```markdown
## Agent 模型策略

- 所有实现、修复、任务审查和最终审查子 Agent 固定使用 `deepseek-v4.1-flash`。
- 主 Agent 负责拆分、协调、整合和最终记录，不另行改用其他子 Agent 模型。
- 如需更换模型，必须先获得人工明确批准并同步修改本规则。
```

- [ ] **Step 2: Add bilingual documentation rules**

Add to `docs/AI-WORKFLOW.md`:

```markdown
## 双语文档

- 面向用户的完整英文文档必须提供 `.zh-CN.md` 中文副本。
- 中文副本与原文档位于同一目录，文件名使用 `<source>.zh-CN.md`。
- 中文是中文用户可直接阅读的正式交付物，不是临时翻译稿。
- 任意一侧内容变化时，必须在同一个提交中同步修改另一侧。
- 每对文档登记在 `docs/bilingual-docs.json`；新增英文完整文档必须同时登记中文副本。
- 中文主文档不强制创建英文副本；一旦创建英文完整版本，同样纳入配对清单。
- 翻译必须保留规范含义、数字、版本、配置键、类名和链接；示例可以按语言习惯调整。
```

Add the same requirements to `CONTRIBUTING.md` under `文档要求`.

- [ ] **Step 3: Create the pair registry**

Create `docs/bilingual-docs.json`:

```json
{
  "pairs": [
    {
      "source": "CONTEXT.md",
      "chinese": "CONTEXT.zh-CN.md"
    },
    {
      "source": "docs/adr/0001-dependencies-as-public-bom.md",
      "chinese": "docs/adr/0001-dependencies-as-public-bom.zh-CN.md"
    },
    {
      "source": "docs/adr/0002-local-verification-before-central.md",
      "chinese": "docs/adr/0002-local-verification-before-central.zh-CN.md"
    },
    {
      "source": "docs/adr/0003-vertical-slices-before-breadth.md",
      "chinese": "docs/adr/0003-vertical-slices-before-breadth.zh-CN.md"
    },
    {
      "source": "docs/adr/0004-http-semantics-with-optional-envelope.md",
      "chinese": "docs/adr/0004-http-semantics-with-optional-envelope.zh-CN.md"
    },
    {
      "source": "docs/adr/0005-error-vocabulary-is-user-owned.md",
      "chinese": "docs/adr/0005-error-vocabulary-is-user-owned.zh-CN.md"
    },
    {
      "source": "docs/adr/0006-trusted-trace-context.md",
      "chinese": "docs/adr/0006-trusted-trace-context.zh-CN.md"
    },
    {
      "source": "docs/adr/0007-apache-license-2.md",
      "chinese": "docs/adr/0007-apache-license-2.zh-CN.md"
    },
    {
      "source": "docs/adr/0008-human-gated-task-branches.md",
      "chinese": "docs/adr/0008-human-gated-task-branches.zh-CN.md"
    }
  ]
}
```

- [ ] **Step 4: Create the Chinese glossary**

Create `CONTEXT.zh-CN.md` as a Chinese translation of every term in `CONTEXT.md`.

Requirements:

- Preserve each canonical English term exactly in bold.
- Translate the definition and `_Avoid_` list into natural Chinese.
- Keep the project description and language policy.
- Add at the bottom:

```markdown
> 本文是 [English canonical glossary](CONTEXT.md) 的中文同步版本。
```

Add at the top of `CONTEXT.md`:

```markdown
> 中文版本：[CONTEXT.zh-CN.md](CONTEXT.zh-CN.md)
```

- [ ] **Step 5: Create the Chinese ADR copies**

For each of the eight English ADRs:

- Translate the title and every normative paragraph into Chinese.
- Preserve identifiers, values, mode names, Maven artifact names, Java names, and statuses exactly.
- Keep the same number of normative paragraphs.
- Add at the bottom:

```markdown
> 本文是上方英文 ADR 的中文同步版本。
```

- Add a top link in the English ADR to its `.zh-CN.md` version.

For ADR 0008, preserve all three temporal exceptions:

- Original milestone-level branch exception.
- Phase 1 automatic execution exception.
- Return to human approval before Phase 2.

- [ ] **Step 6: Link the Chinese documents**

Update `docs/adr/README.md` to show both English and Chinese links for every ADR.

Update `docs/README.md` and root `README.md` so Chinese readers can reach:

- `CONTEXT.zh-CN.md`.
- The Chinese ADR copies.
- `docs/bilingual-docs.json`.

- [ ] **Step 7: Implement pair and same-commit verification**

Create `scripts/verify-bilingual-docs.ps1`:

```powershell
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
```

- [ ] **Step 8: Run the check in CI**

Modify `.github/workflows/ci.yml`:

- Set checkout `fetch-depth: 0`.
- Add job env:

```yaml
    env:
      BILINGUAL_BASE_SHA: ${{ github.event.pull_request.base.sha || github.event.before }}
```

- Add before the Maven model step:

```yaml
      - name: Verify bilingual documentation
        run: pwsh -File ./scripts/verify-bilingual-docs.ps1
```

- Keep the existing `deepseek-v4.1-flash` rule in documentation; CI itself does not invoke subagents.

- [ ] **Step 9: Verify**

Run:

```powershell
.\scripts\verify-bilingual-docs.ps1
$env:BILINGUAL_BASE_SHA = (git merge-base origin/main HEAD)
.\scripts\verify-bilingual-docs.ps1
git diff --check
```

Expected:

- The first run validates all pairs exist and are non-empty.
- The second run validates both sides changed in this branch for English canonical documents.
- `git diff --check` exits with code 0.

- [ ] **Step 10: Commit**

```powershell
git add CONTEXT.md CONTEXT.zh-CN.md README.md CONTRIBUTING.md docs/ AI-WORKFLOW.md .github/workflows/ci.yml scripts/verify-bilingual-docs.ps1
git commit -m "docs: require bilingual documentation sync"
```
