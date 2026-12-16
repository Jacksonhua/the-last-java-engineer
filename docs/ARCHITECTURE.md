# 总体架构

## 仓库边界

以下为目标仓库结构。`knowledge/` 和 `handbook/` 会在对应里程碑产生真实内容时创建，当前不应为了目录完整提前建立空壳。`production-lab/` 已产生真实案例，按一案例一文件的结构独立维护。

```text
the-last-java-engineer/
|-- README.md
|-- CONTEXT.md
|-- CONTRIBUTING.md
|-- TODO.md
|-- pom.xml
|-- docs/
|   |-- README.md
|   |-- PROJECT.md
|   |-- ARCHITECTURE.md
|   |-- TECH-STACK.md
|   |-- MODULE-PLAN.md
|   |-- CONTRACTS.md
|   |-- COMPATIBILITY.md
|   |-- RELEASE-SUPPORT.md
|   |-- ADOPTION.md
|   |-- ROADMAP.md
|   |-- AI-WORKFLOW.md
|   |-- plans/
|   `-- adr/
|-- framework/
|   |-- pom.xml
|   |-- java-legacy-dependencies/
|   |-- java-legacy-parent/
|   |-- java-legacy-common/
|   |-- java-legacy-starters/
|   `-- java-legacy-samples/
|-- production-lab/
|   |-- README.md            # 案例索引与模块约定
|   `-- cases/               # 一案例一文件
|-- knowledge/               # M5
|-- handbook/                # M6
`-- progress/
```

`framework` 承载可发布的 Java 制品。`production-lab`、`knowledge` 和 `handbook` 是独立内容域，不得作为 Framework 的 Maven 模块。

Production Lab 的入口是 `production-lab/README.md`，单个案例使用 `cases/NNN-kebab-case.md`。`docs/` 只负责架构、模块规划和导航，不保存案例正文。

## 构建入口

```text
/pom.xml                 仓库级聚合器，只聚合 framework
/framework/pom.xml       Framework 反应堆
```

根聚合器保证仓库根目录的 Maven Wrapper 命令成立；`framework` 仍可独立构建。聚合器不承载依赖版本和构建规则。

## Maven 发布模型

项目采用与 Spring Boot 相同的两层模型：

```text
java-legacy-dependencies       独立可导入 BOM
          ^
          | 继承
java-legacy-parent             构建规则 Parent
          ^
          | 继承
内部 Common / Starter 模块
```

- `java-legacy-dependencies` 导入 Spring Boot 2.7.18 BOM，并管理第三方与自研模块版本。
- `java-legacy-parent` 继承 Dependencies，统一编译、测试、编码和插件配置。
- 业务项目只导入 Dependencies BOM，不必继承项目 Parent。
- 不保留单独的 `java-legacy-bom` 制品。

实现时必须在干净环境中验证 Reactor 内的 BOM 解析和本地安装，不能假设模型构建顺序天然正确。

## 第一条垂直切片

```text
common-exception      common-web
          \            /
           starter-web
                |
            sample-web
```

`common-exception` 与 `common-web` 保持无 Spring Web 依赖，`starter-web` 负责 Spring MVC 集成。

第一阶段不创建 `common-core`。只有出现同时被多个模块使用、且不属于异常或 Web 边界的基础抽象时，才新增该模块。

## Web 响应链路

```text
Controller
    |
    v
ResponseBodyAdvice
    |
    +-- 已是 ApiResponse：原样返回
    +-- ResponseEntity / Resource / 流式内容：原样返回
    +-- @SkipApiResponse：跳过正常返回值包装
    +-- 普通 JSON：包装为 ApiResponse<T>

Exception
    |
    v
@RestControllerAdvice
    |
    +-- ApiException -> ErrorCode + status
    +-- ErrorCodeResolver 用户映射
    +-- 最小框架兜底
```

`starter-web` 是显式 opt-in。引入后默认 `Response Mode=STANDARD`，配置为 `OFF` 时不介入现有 Controller 和异常处理。

## 公开响应契约

```json
{
  "success": false,
  "code": 404,
  "message": "资源不存在",
  "data": null,
  "traceId": "..."
}
```

- `code` 始终是整数。
- `message` 始终是字符串。
- 错误码目录由使用者通过枚举或配置定义。
- 成功默认使用 `code=0` 和可配置消息。
- 框架不增加 `errors`、`details` 或字段错误数组。
- `traceId` 在响应体、响应头和日志上下文之间保持一致。

## 状态与安全边界

- `STANDARD` 保留真实 HTTP 状态。
- `FIXED_200` 只改写 Starter 能接管的 Controller 返回值和 API 异常。
- 未处理异常、认证失败、容器 404 和协议错误保留真实状态。
- 原始异常消息和堆栈不得直接返回客户端。
- 客户端提供的 trace 请求头默认不受信任。

## 测试边界

- Common 模块使用单元测试验证纯 Java 契约。
- Starter 使用自动配置测试验证条件装配。
- MVC 行为使用 MockMvc 或真实 HTTP 测试验证。
- `sample-web` 必须通过外部使用方式验证 BOM 和 Starter。
- CI 必须在真实 Java 8 环境运行，而不是只设置 `source/target=1.8`。

公开 API、响应字段、配置键和自动配置行为以 [公开契约](CONTRACTS.md) 为语义入口。版本和运行时边界以[兼容性策略](COMPATIBILITY.md)为准；仓库结构图中的规划目录不代表当前已实现内容。

## 相关 ADR

- [0001 Dependencies 作为公共 BOM](adr/0001-dependencies-as-public-bom.md)
- [0002 本地验证优先于 Central 发布](adr/0002-local-verification-before-central.md)
- [0003 垂直切片优先](adr/0003-vertical-slices-before-breadth.md)
- [0004 可选响应封装与 HTTP 语义](adr/0004-http-semantics-with-optional-envelope.md)
- [0005 用户拥有的错误词汇](adr/0005-error-vocabulary-is-user-owned.md)
- [0006 可信 trace 上下文](adr/0006-trusted-trace-context.md)
- [0007 Apache License 2.0](adr/0007-apache-license-2.md)
