# The Last Java Engineer

The Last Java Engineer 是一个总括项目，通过可复用框架、可复现的生产案例、结构化知识档案和工程指南，保留传统 Java 后端工程实践。

## 语言

**The Last Java Engineer**：
用于指代保留传统 Java 后端工程实践的总括项目的规范名称。
_避免_：Java Legacy Project

**Legacy Baseline**：
项目所有构件固定采用的 Java 8 和 Spring Boot 2.7.18 兼容目标。
_避免_：Latest Java、supported platform

**Java Legacy Framework**：
提供可复用 Java 工程组件的一等子项目。
_避免_：The framework、the project

**Production Lab**：
包含可复现生产故障案例及其解决方案的一等子项目。
_避免_：Production practice、incident collection

**Java Knowledge Archive**：
按原理和证据组织 Java 技术知识的一等子项目。
_避免_：Interview notes、study notes

**Engineering Handbook**：
记录工程规范、方法和流程指南的一等子项目。
_避免_：Docs、guidelines

**ApiResponse**：
HTTP API 结果的规范响应封装。
_避免_：Result、R、response wrapper

**ErrorCode**：
由使用方拥有，为 API 错误提供稳定的机器可读整数代码和人类可读消息。
_避免_：Framework error catalog、global error enum

**ApiException**：
将 ErrorCode 与明确的结果状态组合在一起的项目异常契约。
_避免_：BusinessException、WebException

**ErrorCodeResolver**：
由使用方可覆盖的映射，将框架抛出的异常转换为 ErrorCode。
_避免_：Global exception enum、error dictionary

**TraceId**：
由响应正文、响应元数据和日志上下文共享的请求关联标识符。
_避免_：Request number、transaction ID

**Response Mode**：
starter-web 响应集成所配置的行为：`OFF`、`STANDARD` 或 `FIXED_200`。
_避免_：Response switch、enabled flag

**SkipApiResponse**：
一种类或方法标记，用于将控制器端点排除在自动成功响应封装之外，同时不禁用错误转换。
_避免_：RawResponse、IgnoreAdvice

> 本文是 [English canonical glossary](CONTEXT.md) 的中文同步版本。
