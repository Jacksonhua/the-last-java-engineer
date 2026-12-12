# 贡献指南

## 开始之前

1. 阅读 [项目定义](docs/PROJECT.md)、[架构](docs/ARCHITECTURE.md) 和 [AI 工作流](docs/AI-WORKFLOW.md)。
2. 检查 [CONTEXT.md](CONTEXT.md) 中的规范术语。
3. 在 [progress/data/progress.json](progress/data/progress.json) 中找到对应里程碑和任务。
4. 检查相关 ADR，确认没有与既有决策冲突。

## 开发流程

1. 从当前里程碑领取一个范围明确的任务。
2. 先建立失败测试或明确的验证方式。
3. 实现最小可工作切片。
4. 运行真实 Java 8 构建。
5. 更新文档与任务状态。
6. 提交 Pull Request 并说明决策、测试和风险。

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
- 变更范围与任务一致。
- 测试命令和结果可复核。
- 破坏性变化、迁移影响和回滚方式已说明。
- 未完成项明确列出，不能隐藏在总结中。

## 许可证

提交代码即表示贡献者同意按照 Apache License 2.0 授权其贡献。
