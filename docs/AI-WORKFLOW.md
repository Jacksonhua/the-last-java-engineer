# AI Coding 工作流

## 目标

Cursor、Codex、Claude Code 和其他编码工具可以参与同一项目，但必须读取同一套设计基线，遵循同一套任务拆分、验证和文档更新规则。

## 交付单元

- **Milestone** 是一个阶段的交付集合，由多个可独立验收的 Task 组成。
- **Task** 是最小的独立交付单元，必须能够单独测试、审查、合并和回滚。
- **Feature Branch / Pull Request** 与 Task 一一对应，不按整个 Milestone 创建功能分支。
- 一个 Task 可以包含多个提交，但同一分支不得混入其他 Task 的改动。

分支命名：

| 范围 | 约定 |
| --- | --- |
| Production Lab | `feature/lab/<task-slug>` |
| M1 Framework | `feature/m1/task<N>-<task-slug>` |
| 工作流/工程规范 | `feature/workflow/<task-slug>` |
| 其他领域 | `feature/<domain>/<task-slug>` |

`main` 是稳定主分支。每个 Task 必须从最新 `origin/main` 创建独立分支，完成并提交后推送到 `origin`，默认随后停止并等待下一步指示。未经人工明确批准，不合并到 `main`；已记录的自动执行例外按对应规则执行。

## 会话与 Worktree

- 每个 AI 编码会话必须拥有一个专属 Git worktree，不与其他会话共享同一个可写工作目录、暂存区或当前分支。
- 同一会话内的多个 Task 复用该会话的 worktree，但不得复用旧 Task 的分支。每个新 Task 都必须在当前 worktree 中从最新 `origin/main` 新建分支。
- 同一分支不能同时在多个 worktree 中 checkout。多会话可以同时 `fetch`，但不得操作其他会话的 worktree、分支、暂存区或未提交改动。
- `AGENTS.md` 是编码代理在本仓库工作时必须执行的规则；本文件记录流程背景和约定。

新会话首次创建专属 worktree 和第一个 Task 分支：

```powershell
git fetch origin --prune
git worktree add <worktree-dir> -b <task-branch> origin/main
```

同一会话开始下一个已批准 Task 时，复用当前 worktree，但新建分支：

```powershell
git fetch origin --prune
git switch -c <new-task-branch> origin/main
```

创建或切换 Task 分支前，当前 worktree 必须没有不属于当前 Task 的未提交改动。若存在其他 Task 的改动，应立即停止并报告，不得把它们带入新分支。

## 信息来源优先级

1. `CONTEXT.md` 中的规范术语。
2. `docs/adr/` 中已接受的架构决策。
3. `docs/README.md` 所索引的项目、架构、契约、兼容、技术栈、模块和路线图文档。
4. `progress/data/progress.json` 中的任务状态和范围。
5. `TODO.md` 中尚未完成的工作。
6. 当前代码与测试。
7. 对话中的临时讨论。

临时讨论不能覆盖已落盘决策。出现冲突时，先指出冲突并更新文档，再修改代码。

## 标准执行流程

1. 从 `docs/README.md` 读取相关文档、ADR、当前 `TODO.md`、任务和现有代码。
2. 确认任务属于哪个里程碑和模块。
3. 确认并进入本会话专属 worktree；从最新 `origin/main` 为当前 Task 创建一个全新分支，不复用已完成的 Task 分支。
4. 列出影响范围、依赖和验收标准。
5. 先设计公开接口和失败路径。
6. 以最小垂直切片实现。
7. 编写与风险匹配的测试。
8. 在真实 Java 8 环境执行 Maven 验证。
9. 更新文档、ADR 和任务 JSON。
10. 执行技术审查，提交当前 Task 的改动，并把对应 Feature 分支推送到 `origin`。
11. 按审批门禁停止执行，向人工汇报分支、提交号、完成内容、测试结果、已知风险和待审批事项。
12. 默认只有人工明确批准后，才能合并到 `main` 并开始下一个 Task；开始下一个 Task 时复用本会话 worktree，并从最新 `origin/main` 新建分支。已记录的自动执行例外按其规则处理。

## 审批门禁

- 子 Agent 可以执行具体实现、测试和自检，但不能批准自己的任务。
- 主 Agent 负责技术审查、验证证据和范围检查。
- 主 Agent 的技术批准不能替代人工最终批准，已记录的自动执行例外除外。
- 每个 Task 完成后必须提交并推送对应 Feature 分支；未提交或未推送不能视为完成。
- 默认一个 Task 完成后必须停止，不得自动进入下一个 Task；已记录的自动执行例外除外。
- 未经人工批准（或适用的自动执行例外），不得合并到 `main`、修改下一个任务或继续扩展当前功能。
- 所有 Feature 分支都必须推送到 `origin`。
- 已合并的远程 Feature 分支默认保留，不得在未获批时删除。
- 如果任务范围发生变化，先停止并向人工说明，不能自行扩大任务。

### Phase 1 自动执行例外

Phase 1 的垂直切片任务范围明确、风险较低，按以下例外执行：

- 仍然保持一个会话一个 worktree、一个 Task 一个全新 Feature 分支和一个 Pull Request。
- 子 Agent 完成实现、测试和自检后，主 Agent 必须执行独立技术审查。
- 审查没有 Critical/Important 问题，且托管 Java 8 CI 通过后，主 Agent 可以直接 Squash merge 并开始下一个 Phase 1 Task，无需逐项人工批准。
- 每次合并后执行 `git fetch origin --prune`，在同一会话 worktree 内从最新 `origin/main` 创建下一个 Task 的新分支，不复用已合并分支。
- Phase 1 全部完成后必须停止；进入 Phase 2 前恢复人工最终批准门禁。
- 出现阻塞、范围歧义、Critical/Important 问题、公开契约破坏或需要扩大任务范围时，立即停止并交人工决定。

## 当前例外

`phase-0-foundation` 是在本流程确定前创建的历史集成分支。人工已明确批准：先在该分支完成 M0，并将它作为一次性 Milestone 例外整体验收。该分支不得用于 M1 或后续里程碑；从 M1 开始，每个 Task 必须使用独立 Feature 分支和 Pull Request。Phase 1 使用上述自动执行例外，Phase 1 完成后恢复逐 Task 人工批准。

## 修改边界

- 不擅自升级 Java、Spring Boot 或 Maven 基线。
- 不引入与当前垂直切片无关的模块。
- 不通过注释模拟未完成功能。
- 不删除已有测试来获得通过结果。
- 不虚构命令、测试或发布结果。
- 不把未验证的对话结论写成项目事实。
- 不修改用户已有且与任务无关的变更。

## 决策处理

- 新术语出现时立即更新 `CONTEXT.md`。
- 满足“难以逆转、缺少上下文会令人意外、存在真实取舍”时新增 ADR。
- 状态变更只修改 `progress/data/progress.json`。
- 任务范围变化时，同时更新 JSON 与对应规划文档。
- 实施计划保存在 `docs/plans/`，长期稳定规则应提炼到对应规范文档。
- 文档中的示例必须与当前代码一致，不能展示尚未实现的能力。

## TODO 维护

- `TODO.md` 只保留尚未完成的工作，是下一步行动的实时清单。
- 任务完成或取消后，立即从 `TODO.md` 移除，不保留勾选历史。
- 已完成状态、证据和历史记录由 `progress/data/progress.json` 与 Git 提交保存。
- 每次开始和结束一个 Task 时，都要检查 `TODO.md` 是否仍是当前最新状态。

## 任务状态

| 状态 | 含义 |
| --- | --- |
| `todo` | 尚未开始 |
| `in_progress` | 已开始且未满足验收 |
| `blocked` | 存在明确阻塞，JSON 必须记录原因 |
| `done` | 验收完成并有可复核证据 |

只有完成验收标准的任务才能标记为 `done`。
