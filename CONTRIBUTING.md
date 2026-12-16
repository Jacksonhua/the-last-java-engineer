# 贡献指南

## 开始之前

1. 阅读 [AGENTS.md](AGENTS.md)、[项目定义](docs/PROJECT.md)、[架构](docs/ARCHITECTURE.md) 和 [AI 工作流](docs/AI-WORKFLOW.md)。
2. 检查 [CONTEXT.md](CONTEXT.md) 中的规范术语。
3. 在 [progress/data/progress.json](progress/data/progress.json) 中找到对应里程碑和任务。
4. 检查相关 ADR，确认没有与既有决策冲突。

## 开发流程

1. 从当前里程碑领取一个范围明确的任务。
2. 确认当前会话的专属 Git worktree。新会话使用自己的 worktree；已有会话复用该 worktree，但每个新 Task 都必须从最新 `origin/main` 新建分支，不复用旧 Task 分支。
3. 先建立失败测试或明确的验证方式。
4. 实现最小可工作切片。
5. 运行真实 Java 8 构建。
6. 更新文档与任务状态。
7. 完成主 Agent 技术审查，提交当前 Task 的改动并推送对应 Feature 分支。
8. 提交 Pull Request 并说明决策、测试和风险。
9. 按审批门禁停止执行；默认等待人工批准，不开始下一个任务。

远程仓库：

```text
origin = https://github.com/Jacksonhua/the-last-java-engineer.git
```

新会话首次创建专属 worktree 和第一个 Task 分支：

```powershell
git fetch origin --prune
git worktree add <worktree-dir> -b <task-branch> origin/main
```

同一会话开始下一个已批准 Task 时，复用当前 worktree，但从最新 `origin/main` 新建分支：

```powershell
git fetch origin --prune
git switch -c <new-task-branch> origin/main
```

一个会话只使用一个专属 worktree；一个 Task 对应一个全新 Feature 分支和一个 Pull Request。每个 Task 完成后必须提交并推送该分支。一个 Milestone 由多个 Task 分支组成，不使用 Milestone 级长效功能分支。

分支命名：

| 范围 | 约定 |
| --- | --- |
| Production Lab | `feature/lab/<task-slug>` |
| M1 Framework | `feature/m1/task<N>-<task-slug>` |
| 工作流/工程规范 | `feature/workflow/<task-slug>` |
| 其他领域 | `feature/<domain>/<task-slug>` |

## 人工审批门禁

- 子 Agent 不批准自己的实现。
- 主 Agent 先完成技术审查并汇报证据。
- 每个 Task 完成后必须提交并推送对应 Feature 分支；未提交或未推送不能视为完成。
- 默认在人工最终批准前不合并 `main`，也不开始下一个 Task；`docs/AI-WORKFLOW.md` 中已启用的自动执行例外除外。
- 任务完成并推送后默认必须停下来等待人工干预，不能连续自动执行任务；已记录的自动执行例外除外。
- Feature 分支全部推送；合并后的远程分支默认保留。
- 未经人工明确批准，不拆分、扩大、合并或重写已有任务范围。

## 提交要求

- Java 8 编译通过。
- Spring Boot 2.7.18 兼容。
- Maven Reactor 构建通过。
- 核心行为有单元测试或集成测试。
- Starter 变更包含自动配置测试。
- 公开 API、配置项和行为变化已更新文档。
- 没有明文密钥、敏感数据和不安全默认值。
- 不包含与任务无关的大规模重构。

## 文档要求

- 说明文档以中文为主。
- 代码、类名、配置键和公开 API 使用英文。
- 新术语更新 `CONTEXT.md`。
- 关键架构取舍更新 ADR。
- 任务状态只更新 JSON。
- 进度面板内容不硬编码在 HTML 中。

## Pull Request 检查

- 目标里程碑和任务编号清晰。
- PR 只包含一个 Task，不混入后续任务。
- 变更范围与任务一致。
- 测试命令和结果可复核。
- 破坏性变化、迁移影响和回滚方式已说明。
- 未完成项明确列出，不能隐藏在总结中。

## 许可证

提交代码即表示贡献者同意按照 Apache License 2.0 授权其贡献。
