# 技术栈

## 固定基线

| 类别 | 选择 | 约束 |
| --- | --- | --- |
| Java | 8 | 最低编译和运行基线 |
| Spring Boot | 2.7.18 | 所有 Starter 必须兼容 |
| Spring Framework | 5.3.x | 由 Spring Boot BOM 管理 |
| Maven | 3.8+ | 版本由 Maven Wrapper 固定 |
| Web | Spring MVC | 不使用 WebFlux |
| JSON | Jackson | 由 Spring Boot BOM 管理 |
| 日志 | SLF4J + Logback | 通过 MDC 传递 TraceId |
| 测试 | JUnit 5 + Mockito | MVC 测试可使用 MockMvc |
| CI | GitHub Actions | 必须使用真实 Java 8 |
| 容器 | Docker / Docker Compose | 主要用于 Production Lab |
| 许可证 | Apache License 2.0 | 公开仓库与制品一致 |

MyBatis、MyBatis-Plus、MySQL、Redis 和消息队列在第 2 阶段之后按垂直切片引入，Phase 0 不提前加入。

## Maven 命名

```text
groupId:    io.github.jacksonhua
root package: io.github.jacksonhua.lastjava
initial version: 0.1.0-SNAPSHOT
```

公开制品最终发布到 Maven Central。Phase 0 只验证构建、测试和本地安装，不配置发布凭据。

## 依赖管理

- Spring Boot 相关版本优先通过 `spring-boot-dependencies:2.7.18` 管理。
- 自研模块版本统一在 `java-legacy-dependencies` 中声明。
- 模块不得自行指定与 BOM 冲突的版本。
- 新增依赖必须验证 Java 8 兼容性、维护状态和安全风险。
- 依赖升级不得与功能开发混在同一项任务中。

## Phase 0 质量门禁

- `maven-enforcer-plugin` 检查 Java 和 Maven 最低版本。
- `maven-compiler-plugin` 明确 Java 8 编译参数。
- `maven-surefire-plugin` 执行单元测试。
- Maven Wrapper 固定构建工具版本。
- GitHub Actions 在 Linux 和真实 Java 8 上执行干净构建。
- `.gitignore` 排除构建产物、IDE 文件和本地环境配置。

Phase 0 暂不引入 Checkstyle、SpotBugs、JaCoCo 覆盖率和依赖漏洞扫描流水线。第一条垂直切片产生真实代码后，再按风险逐步加入。

## 兼容性原则

- Java 8 是编译与运行基线，不是建议新系统采用的技术版本。
- 不引入 Jakarta 命名空间或仅支持 Java 17+ 的依赖。
- 自动配置优先使用 Spring Boot 2.7.18 已验证的注册机制。
- 停止维护依赖必须在文档中标注风险和替代方案。
- CI 通过不等同于安全审计；发布前需要单独检查依赖漏洞和运行环境。

## 版本策略

- `0.x`：设计与建设阶段，允许公开 API 调整。
- `1.0`：核心 API、测试、示例和文档达到稳定标准。
- `1.x`：向后兼容的功能扩展。
- `2.0`：只有在存在明确迁移理由时发布。

不为追求版本号而发布。
