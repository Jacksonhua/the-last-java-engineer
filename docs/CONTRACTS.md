# 公开契约

本文件定义框架向使用方承诺的可观察行为。M1 第一条垂直切片完成前，类名和配置键仍可在 ADR 或明确的范围变更中调整；完成后的变更必须同时更新本文件和[兼容性策略](COMPATIBILITY.md)。

## 契约范围

公开契约包括：

- Maven 坐标和 Java 包名。
- 使用方可以编译和调用的公开 Java API。
- HTTP 响应体、HTTP 状态和响应头。
- 自动配置的开启、关闭和覆盖行为。
- 公开配置键及其默认值。
- TraceId 在响应、日志和上下文中的传播规则。
- 框架保证放行或转换的请求与返回值边界。

内部类、私有实现、日志措辞和非公开测试工具不属于公开契约。

## Maven 与包名

```text
groupId:       io.github.jacksonhua
root package:  io.github.jacksonhua.lastjava
initial version: 0.1.0-SNAPSHOT
```

框架制品的版本通过 `java-legacy-dependencies` 管理。业务项目导入 Dependencies BOM，不要求继承项目 Parent。

`sample-web` 和外部 consumer fixture 均只声明 `io.github.jacksonhua:starter-web`，通过 `java-legacy-dependencies` BOM 获得版本、Common 模块和 Spring Boot 2.7.18 依赖。

## Java API

当前第一阶段公开以下语义：

| 类型或能力 | 契约 |
| --- | --- |
| `ApiResponse<T>` | 表达统一 API 结果，固定字段为 `success`、`code`、`message`、`data`、`traceId` |
| `ErrorCode` | 提供整数 `code` 和可展示 `message`，不包含 HTTP 语义 |
| `ApiException` | 组合 `ErrorCode` 与明确结果状态 |
| `ErrorCodeResolver` | 将框架异常映射为使用方拥有的 `ErrorCode` |
| `@SkipApiResponse` | 只跳过正常返回值的自动包装，不关闭错误转换 |
| `Response Mode` | 控制响应集成行为，值为 `STANDARD`、`FIXED_200`、`OFF` |

```text
package: io.github.jacksonhua.lastjava.common.exception
ErrorCode: int getCode(); String getMessage()
ApiException: ErrorCode getErrorCode(); int getHttpStatus()
ErrorCodeResolver: ErrorCode resolve(Throwable throwable); null means no mapping
```

```text
package: io.github.jacksonhua.lastjava.common.web
ApiResponse<T>:
    boolean isSuccess(); int getCode(); String getMessage(); T getData(); String getTraceId()
    static <T> ApiResponse<T> success(T data, String traceId)
    static <T> ApiResponse<T> success(int code, String message, T data, String traceId)
    static <T> ApiResponse<T> failure(int code, String message, String traceId)
@SkipApiResponse:
    @Retention(RUNTIME); @Target({TYPE, METHOD})
```

`ApiResponse.success(data, traceId)` 默认使用 `code=0`、`message=请求成功`，并将 `success` 设为 `true`。自定义 `success` 工厂同样返回成功结果；`failure` 工厂返回 `success=false` 且 `data=null`。`message` 和 `traceId` 不允许为 `null`，成功结果的 `data` 可以为 `null`。

`@SkipApiResponse` 可标记类型或方法，且必须在运行时可见。

精确泛型、包位置和方法签名在 M1 第一条垂直切片中通过实现与测试确定。确定后，示例和签名必须与本文件及代码保持一致。

## HTTP 响应

统一响应体的目标格式：

```json
{
  "success": false,
  "code": 404,
  "message": "资源不存在",
  "data": null,
  "traceId": "..."
}
```

约束：

- `success` 是布尔值。
- `code` 始终是整数。
- `message` 始终是字符串。
- 成功默认使用 `code=0` 和可配置消息。
- 框架不定义全局业务错误码目录。
- 框架不增加 `errors`、`details` 或字段错误数组作为默认公开字段。
- 原始异常消息和堆栈不得直接返回客户端。

## 响应模式

| 模式 | 行为 |
| --- | --- |
| `STANDARD` | 包装可接管的成功响应，转换 API 异常，并保留真实 HTTP 状态 |
| `FIXED_200` | 对 `ApiException` 和使用方 `ErrorCodeResolver` 映射的异常返回 HTTP 200，响应体保留业务结果；框架兜底异常保留真实 HTTP 状态 |
| `OFF` | 自动配置不介入现有 Controller 和异常处理 |

`FIXED_200` 不覆盖认证失败、容器级 404 和协议错误；框架兜底异常（如 404/405/406/415/503）保留真实 HTTP 状态。`OFF` 只关闭 Starter 的响应集成，不删除使用方显式引用的公共类型。

## 放行边界

以下内容不得被成功响应包装器误包装：

- 已经是 `ApiResponse` 的返回值。
- `ResponseEntity`。
- `Resource`、`StreamingResponseBody`、`InputStream`、`OutputStream` 和数组等二进制、文件与流式内容。
- 标记了 `@SkipApiResponse` 的成功返回值。
- 显式配置的排除路径。

只有 200-299 状态允许成功包装。1xx、3xx、4xx、5xx 的 JSON 响应（包括 `@ResponseStatus` 标注的 Controller 返回值）原样放行。

2xx 的既有 `ApiResponse` 不重复包装，只通过公共工厂规范化为当前请求的 TraceId，并保留 `success`、`code`、`message`、`data`。即使方法标记了 `@SkipApiResponse` 或命中排除路径，也必须先完成该 TraceId 规范化。

`@SkipApiResponse` 不跳过异常转换。方法级配置覆盖类级配置。排除路径按 Ant 风格匹配 handler 相对路径，优先使用 Spring MVC 的 `HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE`；URI 回退同时去除 context path 和非默认 DispatcherServlet servlet path，默认 `/` 映射不移除 servlet path。

## 错误转换

处理顺序：

1. `ApiException` 使用自身 `ErrorCode` 和明确状态。
2. 使用方提供的 `ErrorCodeResolver` 映射框架抛出的异常。
3. 没有使用方映射时使用最小框架兜底。

兜底错误码默认使用整数 HTTP 状态，消息使用可配置的通用描述。应用提供的错误词汇优先于框架兜底。
缺少 `@RequestHeader`、`@CookieValue` 等必需绑定值时按 400 处理。
`HttpMediaTypeNotAcceptableException` 按 406 处理，`AsyncRequestTimeoutException` 按 503 处理，
异常类上的 `@ResponseStatus` 决定其状态；`MissingPathVariableException` 和未知异常按 500 处理。

## TraceId

- 优先复用可信的日志或可观察性上下文。
- 没有可信上下文时由服务端生成。
- 客户端请求头默认不受信任。
- 可选的请求头复用默认关闭，开启后仍必须验证值：仅接受以字母或数字开头、长度不超过 128 的 `A-Za-z0-9._:-` 字符串。
- TraceId 在响应体、响应元数据和 MDC 中保持一致。
- 2xx 既有 `ApiResponse` 的 TraceId 必须在 skip/exclude 放行前规范化为当前请求值，使响应体、响应头和 MDC 一致。
- 请求结束后必须清理 MDC；若请求前已存在 TraceId，则恢复原值，避免线程池串扰。

## 配置键

| 配置键 | 默认值 | 说明 |
| --- | --- | --- |
| `java-legacy.web.response.mode` | `STANDARD` | 可选 `STANDARD`、`FIXED_200`、`OFF` |
| `java-legacy.web.response.success-code` | `0` | 成功响应业务码 |
| `java-legacy.web.response.success-message` | `请求成功` | 成功响应消息 |
| `java-legacy.web.response.exclude-paths` | 空 | 不参与成功包装的 Ant 路径列表 |
| `java-legacy.web.trace.header-name` | `X-Request-Id` | TraceId 请求头与响应头名称 |
| `java-legacy.web.trace.trust-incoming-header` | `false` | 是否复用通过校验的客户端 TraceId |
| `java-legacy.web.error.messages.<status>` | 内置 400/401/403/404/405/415/500 文案 | 按状态码配置兜底错误消息 |

未配置状态码的兜底消息为 `请求失败`。`OFF` 下 Starter 不注册响应 Advice、异常处理 Advice 和 TraceId Filter。

## 错误解析顺序

1. `ApiException` 使用自身 `ErrorCode` 与状态。
2. 依次询问容器内全部 `ErrorCodeResolver`，第一个返回非空结果的映射生效。
3. 没有映射时，使用 HTTP 状态码作为业务码，并使用 `java-legacy.web.error.messages` 中的兜底消息。

原始异常消息不会写入响应体。

## 变更规则

- 新增、删除或改变公开行为时，同时更新本文件、测试和[兼容性策略](COMPATIBILITY.md)。
- 需要破坏兼容性的变化必须说明迁移路径。
- 无法回退、影响多个模块或改变使用方接入方式的变化必须新增 ADR。
- 示例不得展示尚未实现或未经测试的能力。
