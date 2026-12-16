# 文档导航

`docs/` 保存项目的稳定设计说明、公开契约、实施计划和架构决策。仓库根目录的 [README](../README.md) 负责项目概览与构建入口，本文件负责说明文档之间的职责和推荐阅读顺序。

## 按角色阅读

### 第一次了解项目

1. [项目说明](../README.md)
2. [项目定义](PROJECT.md)
3. [Production Lab](../production-lab/README.md)
4. [总体架构](ARCHITECTURE.md)
5. [模块规划](MODULE-PLAN.md)
6. [路线图](ROADMAP.md)

### 排查生产问题

1. [Production Lab](../production-lab/README.md)
2. [公开契约](CONTRACTS.md)
3. [兼容性策略](COMPATIBILITY.md)

### 接入或升级框架

1. [使用方接入](ADOPTION.md)
2. [公开契约](CONTRACTS.md)
3. [兼容性策略](COMPATIBILITY.md)
4. [发布与支持](RELEASE-SUPPORT.md)

### 参与开发

1. [领域词汇表](../CONTEXT.md)
2. [架构决策记录](adr/)
3. [技术栈](TECH-STACK.md)
4. [AI Coding 工作流](AI-WORKFLOW.md)
5. [下一步清单](../TODO.md)
6. [进度数据](../progress/data/progress.json)
7. 当前任务对应的实施计划

## 文档职责

| 文档 | 负责内容 | 不负责内容 |
| --- | --- | --- |
| [PROJECT.md](PROJECT.md) | 愿景、服务对象、范围、目标和非目标 | 模块实现细节、任务状态 |
| [Production Lab](../production-lab/README.md) | 可复现的生产故障案例、根因、修复和验证方法 | 框架模块的内部实现细节、单个案例正文 |
| [ARCHITECTURE.md](ARCHITECTURE.md) | 系统边界、模块关系、运行链路和测试边界 | 具体任务进度 |
| [TECH-STACK.md](TECH-STACK.md) | 固定技术基线、依赖原则和质量门禁 | 业务模块职责 |
| [MODULE-PLAN.md](MODULE-PLAN.md) | 模块拆分、职责、准入条件和后续候选 | 当前任务状态 |
| [CONTRACTS.md](CONTRACTS.md) | 对外 API、响应格式、配置和可观察行为 | 内部实现细节 |
| [COMPATIBILITY.md](COMPATIBILITY.md) | 版本、运行时和公开 API 的兼容边界 | 发布步骤 |
| [RELEASE-SUPPORT.md](RELEASE-SUPPORT.md) | 发布目标、版本策略、质量门禁和支持范围 | 具体功能设计 |
| [ADOPTION.md](ADOPTION.md) | 使用方如何评估、接入和升级 | 框架内部开发流程 |
| [ROADMAP.md](ROADMAP.md) | 里程碑顺序与退出标准 | 实时完成百分比 |
| [AI-WORKFLOW.md](AI-WORKFLOW.md) | Task 拆分、审批门禁和 AI 协作规则 | 技术方案本身 |
| [adr/](adr/) | 难以逆转且有真实取舍的架构决策 | 所有日常细节 |
| [plans/](plans/) | 某个 Task 或 Milestone 的历史实施计划 | 长期稳定规范 |
| [TODO.md](../TODO.md) | 尚未完成且需要立即处理的工作 | 已完成历史、设计决策 |
| [progress/data/progress.json](../progress/data/progress.json) | 实时任务状态和验收证据入口 | 长期设计决策 |

## 事实优先级

出现冲突时，按以下顺序处理：

1. [领域词汇表](../CONTEXT.md)中的规范术语。
2. `docs/adr/` 中已接受的架构决策。
3. `docs/` 中已稳定的项目、架构、契约、兼容和发布文档。
4. `progress/data/progress.json` 中的任务范围与状态。
5. `TODO.md` 中尚未完成的工作。
6. 当前代码和测试。
7. 对话中的临时讨论。

临时讨论不能覆盖已落盘决策。发现冲突时，先修正对应文档，再修改代码。

## 目录演进

当前 `docs/` 保持按主题平铺，便于 Phase 0 和 M1 频繁修改。M1 公开契约稳定后，再将稳定规格收拢到 `docs/spec/`；实施计划和 ADR 仍保持独立。

不为了目录整齐创建空壳文档。新增文档必须具有明确读者、稳定职责和实际内容。
