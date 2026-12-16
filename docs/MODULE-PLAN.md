# 模块规划

## 当前范围

Phase 0 只建立构建底座，不创建可对外承诺的 Common 或 Starter。

```text
/pom.xml
/framework/pom.xml
/framework/java-legacy-dependencies
/framework/java-legacy-parent
/framework/java-legacy-samples/sample-web
```

## 第一阶段模块

```text
common-exception      common-web
          \            /
           starter-web
                |
            sample-web
```

| 模块 | 职责 | 明确不负责 |
| --- | --- | --- |
| common-exception | ErrorCode、ApiException、错误解析接口 | Spring MVC、HTTP 序列化 |
| common-web | ApiResponse、SkipApiResponse | ControllerAdvice、自动配置 |
| starter-web | ResponseBodyAdvice、异常转换、TraceId、自动配置 | 定义业务错误码目录 |
| sample-web | 以外部使用方式验证 BOM 和 Starter | 承载框架内部实现 |

## common-exception

```java
public interface ErrorCode {
    int getCode();
    String getMessage();
}

public interface ErrorCodeResolver {
    ErrorCode resolve(Throwable throwable);
}
```

- `ErrorCode` 只表达整数 code 和可展示 message。
- `ApiException` 组合 `ErrorCode` 与明确结果状态。
- `common-exception` 不依赖 Spring。
- 应用提供的 `ErrorCodeResolver` 优先于框架兜底。
- 框架不提供全局业务错误枚举。

具体接口签名在实现前必须用第一条垂直切片验证，避免为了“完整”提前锁死泛型或异常层级。

## common-web

- `ApiResponse<T>` 固定字段为 `success`、`code`、`message`、`data`、`traceId`。
- 成功默认 `code=0`，消息可配置。
- 不增加 `errors` 或字段错误数组。
- `@SkipApiResponse` 仅跳过正常返回值的自动包装。
- `common-web` 不负责扫描注解或执行 MVC 转换。

## starter-web

- 通过显式引入 Starter 完成 opt-in。
- 默认 `Response Mode=STANDARD`。
- 支持 `STANDARD`、`FIXED_200`、`OFF`。
- 固定使用 `ResponseBodyAdvice + @RestControllerAdvice`，不提供 Filter/AOP 机制切换。
- 默认包装普通 JSON Controller 返回值。
- `ApiResponse`、`ResponseEntity`、二进制、流式和排除路径原样放行。
- TraceId 复用可信上下文，否则由服务端生成。
- 使用自动配置测试验证开启、关闭和覆盖行为。

## Production Lab

```text
production-lab/
|-- README.md
`-- cases/
    |-- 001-filter-autowired-null-in-external-tomcat.md
    |-- 002-database-password-rotation-socket-exhaustion.md
    `-- 003-response-encryption-content-length-truncation.md
```

- Production Lab 是一等内容模块，但不是 Framework 的 Maven 模块。
- `README.md` 只维护案例索引、模块边界和写作约定。
- 一个案例一个文件，统一存放在 `cases/` 目录。
- 文件名使用 `NNN-kebab-case.md`，编号按案例加入顺序递增。
- 每个案例必须自包含现象、最小复现、根因、修复和验证方式。
- `docs/` 不保存案例正文，只提供模块导航和架构说明。

## 后续模块

| 阶段 | 候选模块 | 进入条件 |
| --- | --- | --- |
| Starter 扩展 | validation、json、crypto、sensitive、id、log、redis、mybatis、lock、mq | 每个模块都有真实使用场景和垂直切片 |
| 脚手架 | sample-complete、项目模板 | BOM、Starter 和配置契约稳定 |
| Production Lab | JVM、并发、MySQL、Redis、MQ、Spring 故障案例 | 统一实验模板和安全清理规则就绪 |
| Knowledge Archive | Java、JVM、并发、Spring、数据库、中间件 | 每篇文章具备事实、实验和参考来源 |

## 模块准入规则

- 模块必须有单一、可解释的职责。
- 模块之间不得形成循环依赖。
- Common 不得依赖 Starter。
- 不创建没有真实内容的占位模块。
- 核心功能必须有测试和使用文档。
- 自动配置必须具备条件装配测试。
- 模块拆分必须减少真实复杂度，而不是增加导航层级。
