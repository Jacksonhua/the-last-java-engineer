# 在可选响应封装中保留 HTTP 语义

HTTP 状态码默认仍然有意义，API 结果可以使用统一的 `ApiResponse<T>` 正文。显式添加 `starter-web` 即选择使用其有明确主张的响应集成，该集成由一个 `Response Mode` 控制：`STANDARD`、`FIXED_200` 或 `OFF`。默认值是 `STANDARD`，它启用响应封装、异常转换和 Trace 传播，同时保留实际的 HTTP 状态。

`FIXED_200` 仅适用于控制器响应和由该 starter 处理的 API 异常。未处理异常、身份验证失败、容器级 404 响应和协议错误保留真实状态，以免监控和网关把基础设施故障视为成功。`OFF` 使自动配置不触碰现有控制器和异常处理。

普通 JSON 控制器结果会被封装，除非它们已经包含 `ApiResponse`、使用 `ResponseEntity`，或者是二进制或流式内容。方法级 `@SkipApiResponse` 会覆盖类级用法，并且只绕过成功响应封装；错误转换仍然有效。

> 本文是上方英文 ADR 的中文同步版本。
