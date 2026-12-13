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

`STANDARD` 包装成功响应并保留真实 HTTP 状态；`FIXED_200` 对可接管的返回值和异常统一返回 HTTP 200。

`OFF` 不注册响应 Advice、异常处理 Advice 或 TraceId Filter。
