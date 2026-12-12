# Common Web

纯 Java 响应契约模块，不依赖 Spring MVC。

```java
ApiResponse<OrderDto> response = ApiResponse.success(order, traceId);
```

成功默认使用 `code=0` 和 `message=请求成功`。需要配置化时使用：

```java
ApiResponse.success(successCode, successMessage, data, traceId);
```

```java
@SkipApiResponse
@GetMapping("/raw")
public byte[] raw() {
    return content;
}
```

`@SkipApiResponse` 只影响成功响应包装，不关闭异常转换。
