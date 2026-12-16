# AGENTS.md

本文件是编码代理在本仓库工作时的强制协作规则。完整背景见 [AI Coding 工作流](docs/AI-WORKFLOW.md) 和 [贡献指南](CONTRIBUTING.md)。

## 一个会话，一个 Git Worktree

- 每个 Codex / AI 编码会话必须使用自己的独立 Git worktree，不与其他会话共享同一个可写工作目录。
- 一个会话从开始到结束复用同一个专属 worktree；不要为同一会话内的每个 Task 重复创建 worktree。
- 会话开始时先确认当前目录、分支和 `git worktree list`。如果当前目录已被其他会话使用，必须在开始修改前创建并进入本会话专用的 worktree。
- Worktree 应位于源码 checkout 之外，建议使用 `~/.codex/worktrees/<repo>` 或项目约定的同级 worktree 目录。
- 新会话进入 worktree：

```powershell
git fetch origin --prune
git worktree add <worktree-dir> -b <task-branch> origin/main
```

- 同一会话开始下一个已批准 Task 时，在当前会话 worktree 内从最新 `origin/main` 新建分支，不另建 worktree，也不继续使用上一个 Task 的分支：

```powershell
git fetch origin --prune
git switch -c <new-task-branch> origin/main
```

- 每个 worktree 只由所属会话操作。不得切换或修改其他会话 worktree 的分支、暂存区或文件。
- 同一个分支不能在多个 worktree 中同时 checkout。

## 一个任务，一个新分支

- 一个 Task 对应一个新分支，分支必须从最新的 `origin/main` 创建；不复用已完成的 Task 分支，不在旧分支上叠加下一个 Task。
- 同一分支可以包含当前 Task 的多个提交，但不得混入其他 Task 的改动。
- 分支命名：

```text
Production Lab:  feature/lab/<task-slug>
M1 Framework:    feature/m1/task<N>-<task-slug>
工作流/工程规范: feature/workflow/<task-slug>
其他领域:        feature/<domain>/<task-slug>
```

- 如果远程已存在同名分支，先确认归属，不得覆盖或强推。

## 完成即提交并推送

- 完成当前 Task 的验证后，必须提交该 Task 的改动并推送对应分支：

```powershell
git status --short
git add -- <task-owned-files>
git diff --cached --check
git commit -m "<type(scope): summary>"
git push -u origin <task-branch>
```

- 只暂存当前 Task 明确拥有的文件，禁止使用 `git add .` 或 `git add -A` 混入其他会话或 Task 的文件。
- 推送前必须确认工作区没有误带无关改动，并记录验证命令和结果。
- 推送成功后，向用户报告分支名、提交号、验证结果和 PR 入口，然后停止；默认不合并到 `main`，不开始下一个 Task。只有人工明确批准，或 `docs/AI-WORKFLOW.md` 中已启用的自动执行例外适用于当前 Task 时，才按对应规则继续。
- 如果验证失败、推送失败或发现范围外改动，不得声称任务完成，应保留现场并明确报告阻塞。

## 多会话约束

- 多个会话共享同一个 Git 仓库对象库和远程，但各自拥有独立的工作区、暂存区和分支。
- 会话之间可以各自 `fetch`；不得对同一本地分支进行并发提交、强推或改写历史，不得修改其他会话的 worktree。
- 会话之间通过 `origin` 上的独立分支交付，不通过共享工作目录传递未提交文件。
- 如遇到 Git 锁冲突，等另一个会话的操作完成后再重试，不得删除锁文件或破坏对方操作。
