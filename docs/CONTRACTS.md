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
| `FIXED_200` | 对可接管的 Controller 返回值和 API 异常返回 HTTP 200，响应体保留业务结果 |
| `OFF` | 自动配置不介入现有 Controller 和异常处理 |

`FIXED_200` 不覆盖未处理异常、认证失败、容器级 404 和协议错误。`OFF` 只关闭 Starter 的响应集成，不删除使用方显式引用的公共类型。

## 放行边界

以下内容不得被成功响应包装器误包装：

- 已经是 `ApiResponse` 的返回值。
- `ResponseEntity`。
- 二进制、文件和流式内容。
- 标记了 `@SkipApiResponse` 的成功返回值。
- 显式配置的排除路径。

`@SkipApiResponse` 不跳过异常转换。方法级配置覆盖类级配置。

## 错误转换

处理顺序：

1. `ApiException` 使用自身 `ErrorCode` 和明确状态。
2. 使用方提供的 `ErrorCodeResolver` 映射框架抛出的异常。
3. 没有使用方映射时使用最小框架兜底。

兜底错误码默认使用整数 HTTP 状态，消息使用可配置的通用描述。应用提供的错误词汇优先于框架兜底。

## TraceId

- 优先复用可信的日志或可观察性上下文。
- 没有可信上下文时由服务端生成。
- 客户端请求头默认不受信任。
- 可选的请求头复用必须验证值。
- TraceId 在响应体、响应元数据和 MDC 中保持一致。
- 请求结束后必须清理 MDC，避免线程池串扰。

## 配置键

公开配置键必须随 `starter-web` 自动配置测试一起落定。落定前不得在 README、示例或接入文档中虚构配置键；落定后必须在本文件记录名称、默认值、允许值和关闭行为。

## 变更规则

- 新增、删除或改变公开行为时，同时更新本文件、测试和[兼容性策略](COMPATIBILITY.md)。
- 需要破坏兼容性的变化必须说明迁移路径。
- 无法回退、影响多个模块或改变使用方接入方式的变化必须新增 ADR。
- 示例不得展示尚未实现或未经测试的能力。
