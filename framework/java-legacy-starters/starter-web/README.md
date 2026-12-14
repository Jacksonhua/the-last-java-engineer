# Starter Web

基于 Spring Boot 2.7 的 Web 集成 Starter，提供统一成功响应、异常转换和 TraceId 传播。

## 依赖

```xml
<dependency>
    <groupId>io.github.jacksonhua</groupId>
    <artifactId>starter-web</artifactId>
</dependency>
```

业务项目导入 `java-legacy-dependencies` BOM 后无需填写版本。

## 配置

```properties
java-legacy.web.response.mode=STANDARD
java-legacy.web.response.success-code=0
java-legacy.web.response.success-message=请求成功
java-legacy.web.response.exclude-paths=/files/**,/stream/**
java-legacy.web.trace.header-name=X-Request-Id
java-legacy.web.trace.trust-incoming-header=false
java-legacy.web.error.messages.400=请求参数错误
```

`STANDARD` 包装 2xx 成功响应并保留真实 HTTP 状态。控制器已经返回 `ApiResponse` 时不会重复包装，
而是保留 `success`、`code`、`message`、`data`，并把 `traceId` 规范化为当前请求的 TraceId。
该规范化先于 `@SkipApiResponse` 和排除路径放行。
1xx、3xx、4xx、5xx 的 JSON 响应（包括 `@ResponseStatus` 标注的返回值）原样返回，不做包装。
`FIXED_200` 仅对 `ApiException` 和使用方 `ErrorCodeResolver` 映射的异常强制返回 HTTP 200；
框架兜底异常保留真实 HTTP 状态，包括 406、503、`@ResponseStatus` 标注状态；
`MissingPathVariableException` 和未知异常按 500 处理。

排除路径按 Ant 风格匹配 handler 相对路径，优先使用 Spring MVC 的 handler mapping 路径属性。
URI 回退去除了 context path 和非默认 DispatcherServlet servlet path；默认 `/` 映射不移除 servlet path。

`OFF` 不注册响应 Advice、异常处理 Advice 或 TraceId Filter。
