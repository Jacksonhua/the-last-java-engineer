# 踩坑记录 03：Controller 返回 String，响应体加密后长度被截断

案例基线为 Java 8、Spring Boot 2.7.18，Controller 直接返回 `String`，应用通过 `ResponseBodyAdvice`、过滤器或响应包装器对响应体进行加密。

## 问题现象

接口本地调用时看起来正常，但客户端收到的密文始终比完整密文短一截，解密时出现认证标签校验失败、JSON 解析失败或密文尾部缺失。服务端日志中没有明显异常，Controller 返回的明文本身也是完整的。

例如，明文经过 UTF-8 编码后是 120 字节，加密并 Base64 编码后是 220 字节，但响应头中的 `Content-Length` 仍然是 120 或 120 个字符对应的长度。HTTP 客户端按照响应头只读取 120 字节，后面的 100 字节被截断。

需要先区分两个现象：

- 应用实际只写出了部分密文。
- 应用写出了完整密文，但 `Content-Length` 小于实际响应体，客户端或代理只转发、读取前一部分。

第二种情况更常见，因为业务代码和加密代码通常都不报错。

## 最小复现

Controller 返回字符串：

```java
@RestController
public class DemoController {

    @GetMapping("/api/demo")
    public String demo() {
        return "{\"message\":\"response encryption\"}";
    }
}
```

响应处理中加密后，错误地使用了明文长度：

```java
String plainText = String.valueOf(body);
String encryptedText = encrypt(plainText);

response.getHeaders().setContentLength(plainText.length());
return encryptedText;
```

这段代码有两个问题：

- `Content-Length` 描述的是响应体字节数，不是 Java `String.length()` 的字符数。
- 加密后的响应体通常比明文更长，不能继续使用明文长度。

对于 UTF-8 中文、emoji、带随机 IV 的 AES、带认证标签的 AES-GCM，或者经过 Base64 编码的密文，字符数和字节数都可能不同，密文长度也一定不能简单沿用明文长度。

## 根因分析

HTTP 的 `Content-Length` 表示消息体的字节数。响应加密会改变消息体内容，也可能改变消息体长度：

- AES、RSA 等算法可能增加填充和认证标签。
- 每次请求使用随机 IV、nonce 或盐值时，编码后的长度可能变化。
- Base64 编码大约会把原始字节数扩大为原来的 4/3，并可能附加填充字符。
- 加密结果转成字符串后，还要再次按实际字符集计算字节数。

如果先写入明文长度，再写入密文，客户端就会按错误长度截取响应。响应头一旦随着第一次写入或 `flushBuffer()` 提交，后续再修改 `Content-Length` 通常已经无效。

还需要注意 `ResponseBodyAdvice` 的转换顺序：Spring 通常会先根据 Controller 原始返回类型选择消息转换器，再调用 `beforeBodyWrite`。如果原返回类型是 `String`，不要在 Advice 中随意返回 `byte[]` 并假设框架会自动切换成字节数组转换器。需要返回字节时，应使用过滤器、响应包装器或自定义消息转换器统一处理。

## 泛型响应包装对象会不会触发这个问题

不会因为返回类型写成 `ApiResponse<String>`、`ResponseEntity<String>` 或其他泛型包装对象而天然触发截断。`String` 只是泛型参数，运行时会发生类型擦除；Spring 最终关心的仍然是序列化完成后实际写出的响应体字节数。

例如，返回项目中的 `ApiResponse<String>`：

```java
@GetMapping("/api/demo")
public ApiResponse<String> demo() {
    return ApiResponse.success("hello", "trace-id");
}
```

Spring 会先把 `ApiResponse<String>` 序列化成完整 JSON，再写出最终 JSON。正常情况下不会因为 `data` 是字符串而截断：

```json
{
  "success": true,
  "code": 0,
  "message": "请求成功",
  "data": "hello",
  "traceId": "trace-id"
}
```

`ResponseEntity<String>` 也是一样。它只是给字符串响应体增加状态码和响应头，不会改变 `Content-Length` 应基于最终响应体字节数计算这一事实。

需要区分两种加密位置：

- 只加密业务字段，然后继续返回 `ApiResponse<String>`：密文成为 JSON 字段的值，Jackson 会序列化加密后的完整对象，长度通常由最终 JSON 自动计算。
- 整个 JSON 响应序列化完成后再次加密：响应体已经从 JSON 变成了密文，必须按密文字节数重新设置 `Content-Length`。

因此，下面的组合不会天然出问题：

```java
String encryptedData = encrypt(data);
return ApiResponse.success(encryptedData, traceId);
```

但下面的处理仍会出现同样的问题：

```java
ApiResponse<String> responseBody = ApiResponse.success(data, traceId);
byte[] plainBytes = objectMapper.writeValueAsBytes(responseBody);
byte[] encryptedBytes = encryptor.encrypt(plainBytes);

servletResponse.setContentLength(plainBytes.length);
servletResponse.getOutputStream().write(encryptedBytes);
```

这里虽然原始返回类型已经是 `ApiResponse<String>`，但整个 JSON 被二次加密后长度发生了变化，继续使用 `plainBytes.length` 仍然会截断。

`ContentCachingResponseWrapper` 也不能自动解决这个问题。它负责缓存响应内容，不会自动识别“缓存内容是明文，最终写出的是密文”并重建长度。使用它时仍然需要保证：

```text
缓存明文
-> 加密得到最终密文字节
-> 按密文字节数设置 Content-Length
-> 再写入原始响应并提交
```

如果 `ResponseBodyAdvice` 的原始返回类型是 `ApiResponse<String>`，Spring 通常会选择能处理该包装对象的 Jackson 转换器。此时也不应随意在 Advice 中返回 `byte[]`，而应使用过滤器、响应包装器或自定义消息转换器完成整包加密。

## 现场排查

先同时保存响应头和响应体，确认头部长度和实际字节数是否一致：

```bash
curl --raw -D /tmp/response-headers.txt \
  -o /tmp/response-body.bin \
  https://example.com/api/demo

cat /tmp/response-headers.txt
wc -c /tmp/response-body.bin
```

如果 `Content-Length` 小于 `response-body.bin` 的字节数，而响应头已经被提交，基本可以确认是加密后没有更新长度。

在加密前后记录长度，但不要记录密钥和完整敏感数据：

```java
byte[] plainBytes = plainText.getBytes(StandardCharsets.UTF_8);
byte[] encryptedBytes = encryptor.encrypt(plainBytes);

System.out.println("plainText.length=" + plainText.length());
System.out.println("plainBytes.length=" + plainBytes.length);
System.out.println("encryptedBytes.length=" + encryptedBytes.length);
System.out.println("contentLength="
        + response.getHeaders().getContentLength());
```

预期关系应当满足：

```text
Content-Length == 实际写出的响应体字节数
```

对于 Base64 文本响应，还应当确认使用的是编码后字符串的字节长度，而不是 Base64 之前的密文字节长度。

同时检查以下处理链路：

- Controller 返回后是否先被 `ResponseBodyAdvice` 处理。
- 外层 Filter 是否再次读取、压缩、包装或改写响应体。
- 响应包装器是否在加密前把明文写入了原始响应。
- `Content-Length`、`Transfer-Encoding`、`Content-Encoding` 是否同时被设置并互相冲突。
- 中间代理是否缓存或修改了 `Content-Length`。
- 测试是否只使用了 MockMvc，因为 MockMvc 不一定会像真实 HTTP 服务器那样按响应头限制客户端读取长度。

## 修复方案一：直接写出密文字节

最稳妥的方式是在响应头提交前完成加密，拿到完整密文字节后写入准确长度：

```java
byte[] plainBytes = plainText.getBytes(StandardCharsets.UTF_8);
byte[] encryptedBytes = encryptor.encrypt(plainBytes);

response.setContentType("application/octet-stream");
response.setContentLength(encryptedBytes.length);
response.getOutputStream().write(encryptedBytes);
response.flushBuffer();
```

这里必须先设置长度，再写入并提交响应。不要把正确的长度设置放到 `flushBuffer()` 之后。

如果响应包装器先缓存了明文，也应等缓存结束后再写出密文：

```java
byte[] plainBytes = buffer.toByteArray();
byte[] encryptedBytes = encryptor.encrypt(plainBytes);

HttpServletResponse originalResponse = (HttpServletResponse) response;
originalResponse.setContentLength(encryptedBytes.length);
originalResponse.setContentType("application/octet-stream");
originalResponse.getOutputStream().write(encryptedBytes);
originalResponse.flushBuffer();
```

包装器不能先把明文复制到原始响应，否则明文长度和响应头可能已经提交。加密包装器应屏蔽下游写入的 `Content-Length`，等密文生成后再对原始响应设置正确值。

## 修复方案二：返回 Base64 密文字符串

如果协议要求响应体是文本形式的密文，可以返回 Base64 字符串，但仍然要按最终字符串的实际字节数设置长度：

```java
byte[] encryptedBytes = encryptor.encrypt(
        plainText.getBytes(StandardCharsets.UTF_8));
String encryptedText = Base64.getEncoder()
        .encodeToString(encryptedBytes);

byte[] responseBytes = encryptedText.getBytes(StandardCharsets.US_ASCII);
response.getHeaders().setContentLength(responseBytes.length);
response.getHeaders().setContentType(
        new MediaType("text", "plain", StandardCharsets.US_ASCII));

return encryptedText;
```

Base64 字符本身是 ASCII，所以编码后的字符串适合使用 US-ASCII 或 UTF-8；但真正应该写入 `Content-Length` 的仍然是最终输出字节数，而不是 `encryptedBytes.length` 或 `encryptedText.length()`。

如果无法提前确定密文总长度，例如采用边加密边输出的流式算法，就不要设置错误的 `Content-Length`。应移除或屏蔽旧的 `Content-Length`，让容器使用 `Transfer-Encoding: chunked`，或者在输出完成后由封装层统一计算长度。

## 验证与回归检查

回归测试至少要覆盖以下场景：

1. 检查响应头中的 `Content-Length` 等于实际响应体字节数。
2. 使用真实 HTTP 服务器或嵌入 Tomcat 发请求，不能只依赖 MockMvc 的响应对象。
3. 服务端写出的密文能够被客户端完整读取并正确解密。
4. 响应体包含中文、emoji 和较长 JSON 时，长度计算仍然正确。
5. Filter、Advice 和响应包装器的执行顺序固定，加密不会在响应提交后执行。
6. 流式响应不会同时设置错误的 `Content-Length` 和 `Transfer-Encoding`。
7. 压缩、加密和日志响应体处理不会重复改写同一份内容。

下面的断言应该作为接口契约的一部分：

```java
// MockMvc 可以校验服务端生成的长度和完整响应体是否一致
MvcResult result = mockMvc.perform(get("/api/demo")).andReturn();
MockHttpServletResponse response = result.getResponse();

assertThat(response.getHeader(HttpHeaders.CONTENT_LENGTH))
        .isEqualTo(String.valueOf(encryptedBytes.length));
assertThat(response.getContentAsByteArray())
        .containsExactly(encryptedBytes);
```

MockMvc 的断言不能替代真实 HTTP 传输测试，因为它不一定会按照 `Content-Length` 模拟客户端截断。还需要使用真实 Tomcat 配合 HTTP 客户端验证完整密文的读取和解密。

最终原则是：加密改变的是实际响应体，任何缓存的长度、校验和、摘要和响应头都必须基于密文重新计算。
