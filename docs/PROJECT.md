# 项目定义

## 愿景

The Last Java Engineer 是一份可运行、可验证、可长期维护的传统 Java 后端技术档案。它不以追逐最新版本为目标，而是保留 Java 8 与 Spring Boot 2.7.18 时代形成并验证过的工程方法。

项目要保存的不是旧语法，而是构建生产系统时的边界判断、故障定位能力、工程规范和技术取舍。

## 服务对象

- 仍需要维护 Java 8 和 Spring Boot 2.x 系统的后端工程师。
- 希望理解传统 Java 框架设计和生产问题成因的学习者。
- 使用 Cursor、Codex、Claude Code 等工具参与项目建设的开发者。
- 需要结构化参考材料的技术负责人和代码审查者。

## 四个交付方向

| 子项目 | 核心问题 | 最终产物 |
| --- | --- | --- |
| Java Legacy Framework | 如何构建系统 | 可导入的 BOM、Common、Starter 和项目脚手架 |
| Production Lab | 系统会遇到什么问题 | 可复现的生产故障实验库 |
| Java Knowledge Archive | 为什么系统这样运行 | 有原理、源码和实验支撑的知识档案 |
| Engineering Handbook | 团队如何稳定交付 | 架构、编码、测试、安全和 AI 协作规范 |

四个方向共用同一套术语、技术基线和质量标准，但知识文章与生产案例不得成为 Framework 的 Maven 子模块。

## 成功标准

- 新项目可以通过 BOM 和 Starter 使用框架，也可以通过脚手架快速启动。
- 每个 Starter 都具备自动配置、条件装配、测试、文档和独立示例。
- 每条垂直切片都由真实使用方验证，而不是只证明模块可以单独编译。
- 每个生产案例都能在资源受限、可清理的实验中复现和定位。
- 技术结论可以区分事实、实验结论和个人经验。
- 不同 AI Coding 工具遵循同一套文档、任务和验收规则。
- 所有公开制品最终具备发布到 Maven Central 的条件。

## 非目标

- 不替代 Spring Boot 或开发新的 ORM、消息队列、缓存基础设施。
- 不追求覆盖全部 Java 技术栈。
- 不为增加模块数量而拆分模块。
- 不将 Java 8 描述为现代系统默认的安全生产基线。
- 不允许 AI 生成未经测试、无法解释或无法维护的代码进入主干。

## 固定约束

- `Legacy Baseline` 为 Java 8 和 Spring Boot 2.7.18。
- 公开 Maven 坐标使用 `io.github.jacksonhua`。
- 公开 Java 根包使用 `io.github.jacksonhua.lastjava`。
- 文档以中文为主，代码、配置键和公开 API 使用英文。
- 项目采用 Apache License 2.0。
- 每个阶段先完成一条可运行的垂直切片，再扩展同类模块。

## 关键决策

架构决策记录位于 [ADR 目录](adr/)。领域术语以仓库根目录的 [CONTEXT.md](../CONTEXT.md) 为准。
