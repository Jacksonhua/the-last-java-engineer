# Reuse trusted trace context or generate a server-side identifier

> 中文版本：[0006-trusted-trace-context.zh-CN.md](0006-trusted-trace-context.zh-CN.md)

The project reuses an existing trace identifier from logging or observability context, otherwise generating one on the server. Client-supplied request headers are not trusted by default; optional header reuse must validate the value. The same `TraceId` is propagated to the response body, response metadata, and MDC, then cleared at the end of the request to prevent thread-pool leakage.
