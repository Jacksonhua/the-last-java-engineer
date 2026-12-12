# Common Exception

纯 Java 异常契约模块，不依赖 Spring。

## 使用方式

```java
public enum OrderError implements ErrorCode {
    ORDER_NOT_FOUND(40401, "订单不存在");

    private final int code;
    private final String message;

    OrderError(int code, String message) {
        this.code = code;
        this.message = message;
    }

    public int getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}
```

```java
throw new ApiException(OrderError.ORDER_NOT_FOUND, 404);
```

`ErrorCodeResolver` 返回 `null` 表示没有映射，调用方继续使用后续解析规则。
