# 路线图与里程碑

路线图描述长期交付顺序；实时任务状态只记录在 [progress/data/progress.json](../progress/data/progress.json)。本文档不维护完成百分比，避免状态不一致。

里程碑是任务集合，不是功能分支单位。每个 Task 必须使用独立 Feature 分支和 Pull Request，完成并推送后停止，等待人工批准再进入下一 Task。

## 里程碑总览

| 里程碑 | 阶段 | 目标 | 退出标准 |
| --- | --- | --- | --- |
| M0 | Phase 0 | 工程底座 | 干净环境可构建、可测试、可本地安装并启动最小 Sample |
| M1 | Phase 1 | 第一条垂直切片 | Sample 仅通过 Dependencies BOM 和 Starter 获得统一响应、异常转换与 TraceId |
| M2 | Phase 2 | Starter 扩展 | 每个新增能力都具备自动配置、测试、文档和真实使用示例 |
| M3 | Phase 3 | 项目脚手架 | 可克隆、可启动、可二次开发，并与 BOM/Starter 共用版本 |
| M4 | Phase 4 | Production Lab 首批 | 10 个安全、可复现、可清理的生产故障实验 |
| M5 | Phase 5 | Knowledge Archive 首批 | 核心知识域具备事实、源码、实验和实践说明 |
| M6 | Phase 6 | Engineering Handbook | 覆盖架构、编码、测试、安全、数据库、性能和 Review |
| M7 | Phase 7 | 文档站与开源运营 | 文档站、版本发布、贡献机制和长期维护流程可用 |

## M0 工程底座

交付：

- Git 仓库和标准文件。
- Maven Wrapper、根聚合器和 Framework 反应堆。
- `java-legacy-dependencies` 与 `java-legacy-parent`。
- 最小 `sample-web`。
- 真实 Java 8 CI。
- 进度面板和 JSON 数据源。

验收：

```powershell
.\mvnw.cmd clean verify
.\mvnw.cmd install
```

随后按 README 启动 `sample-web` 并验证健康检查。

## M1 第一条垂直切片

范围：

```text
common-exception -> starter-web <- common-web
                         |
                     sample-web
```

交付 `ErrorCode`、`ApiException`、`ApiResponse<T>`、`@SkipApiResponse`、ResponseBodyAdvice、异常转换、TraceId 和响应模式配置。

验收：

- `STANDARD`、`FIXED_200`、`OFF` 均有测试。
- 普通 JSON 返回值被包装。
- `ApiResponse`、`ResponseEntity`、文件和流式响应不被误包装。
- `@SkipApiResponse` 只跳过成功包装。
- 用户 `ErrorCodeResolver` 优先于框架兜底。
- 原始异常信息不会暴露。
- TraceId 在响应体、响应头和 MDC 中一致，并在请求结束后清理。

## M2 至 M7

后续里程碑按垂直切片推进。每个任务必须写清楚范围、依赖、验收标准和回滚影响；详情以 JSON 任务数据为准。

`production-lab/` 已作为独立内容模块建立，采用 `README.md` 维护案例索引、`cases/` 一案例一文件的结构。M4 需要在现有结构上补齐证据标准、安全边界和 10 个首批实验。`KNOWLEDGE-PLAN.md` 在 M5 开始前创建，不能只建立目录。
