# 架构决策记录

ADR 记录难以逆转、缺少上下文会令人意外或存在真实取舍的架构决策。已接受的决策优先于普通设计说明；普通文档与 ADR 冲突时，应先修正文档或新增 ADR，不能静默绕过。

## 当前决策

| 编号 | English | 中文 |
| --- | --- | --- |
| 0001 | [Use java-legacy-dependencies as the public BOM](0001-dependencies-as-public-bom.md) | [使用 `java-legacy-dependencies` 作为公共 BOM](0001-dependencies-as-public-bom.zh-CN.md) |
| 0002 | [Verify locally before publishing to Maven Central](0002-local-verification-before-central.md) | [在发布到 Maven Central 前先进行本地验证](0002-local-verification-before-central.zh-CN.md) |
| 0003 | [Build vertical slices before expanding module breadth](0003-vertical-slices-before-breadth.md) | [先构建垂直切片，再扩展模块广度](0003-vertical-slices-before-breadth.zh-CN.md) |
| 0004 | [Preserve HTTP semantics within an optional response envelope](0004-http-semantics-with-optional-envelope.md) | [在可选响应封装中保留 HTTP 语义](0004-http-semantics-with-optional-envelope.zh-CN.md) |
| 0005 | [Keep error vocabulary user-owned](0005-error-vocabulary-is-user-owned.md) | [保持错误词汇归使用方所有](0005-error-vocabulary-is-user-owned.zh-CN.md) |
| 0006 | [Reuse trusted trace context or generate a server-side identifier](0006-trusted-trace-context.md) | [复用可信 Trace 上下文或生成服务端标识](0006-trusted-trace-context.zh-CN.md) |
| 0007 | [Use Apache License 2.0](0007-apache-license-2.md) | [使用 Apache License 2.0](0007-apache-license-2.zh-CN.md) |
| 0008 | [Use one task per feature branch with human approval gates](0008-human-gated-task-branches.md) | [每个功能分支只处理一个 Task，并设置人工审批门禁](0008-human-gated-task-branches.zh-CN.md) |

## 编写规则

- 编号按时间递增，不复用，不用新文件覆盖历史决策。
- 标题直接说明被采用的决策，而不是只写主题。
- 至少说明背景、决策和后果，不只记录结论。
- 替代旧决策时新增 ADR，并明确受影响的旧编号。
- 可执行细节留在架构、契约或兼容文档中，ADR 负责解释为什么这样决定。
