# The Last Java Engineer

> 致那个用 Java 8 写代码的时代。

The Last Java Engineer 是一个以 Java 8 和 Spring Boot 2.7.18 为固定历史基线的传统 Java 后端工程实践项目。它通过可复用框架、生产故障实验、结构化知识档案和工程手册，系统性保留传统 Java 工程师的工程判断与实践经验。

## 当前状态

项目已完成 Phase 0 工程底座：Maven 反应堆、Wrapper、BOM、Parent 和最小 sample-web 均可通过 Java 8 构建、验证与本地安装。下一步是第一条垂直切片。

| 项目 | 基线 |
| --- | --- |
| Java | 8 |
| Spring Boot | 2.7.18 |
| Maven | 3.8+ |
| Maven groupId | `io.github.jacksonhua` |
| Java 根包 | `io.github.jacksonhua.lastjava` |
| 许可证 | Apache License 2.0 |

## 构建

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-1.8'
.\mvnw.cmd -version
.\mvnw.cmd clean verify
.\mvnw.cmd install
.\scripts\verify-phase0.ps1
```

Phase 0 只在本地验证构建和安装，不发布 Maven Central。

## Sample Web

```powershell
.\mvnw.cmd -pl framework/java-legacy-samples/sample-web -am install -DskipTests
.\mvnw.cmd -f framework/java-legacy-samples/sample-web/pom.xml spring-boot:run
```

```powershell
Invoke-RestMethod http://127.0.0.1:8080/api/health
```

## 四个子项目

- **Java Legacy Framework**：可复用组件、Starter 和项目脚手架。
- **Production Lab**：可复现、可定位、可验证的生产故障案例。
- **Java Knowledge Archive**：以原理、源码和实验为证据的知识档案。
- **Engineering Handbook**：工程规范、架构方法和 AI Coding 工作流。

## 设计基线

- [文档导航](docs/README.md)
- [项目定义](docs/PROJECT.md)
- [总体架构](docs/ARCHITECTURE.md)
- [技术栈](docs/TECH-STACK.md)
- [模块规划](docs/MODULE-PLAN.md)
- [公开契约](docs/CONTRACTS.md)
- [兼容性策略](docs/COMPATIBILITY.md)
- [发布与支持](docs/RELEASE-SUPPORT.md)
- [使用方接入](docs/ADOPTION.md)
- [路线图](docs/ROADMAP.md)
- [AI Coding 工作流](docs/AI-WORKFLOW.md)
- [贡献指南](CONTRIBUTING.md)
- [领域词汇表](CONTEXT.md)
- [中文领域词汇表](CONTEXT.zh-CN.md)
- [架构决策记录](docs/adr/)
- [中文架构决策副本](docs/adr/README.md)
- [双语文档配对清单](docs/bilingual-docs.json)

`PRODUCTION-LAB.md` 和 `KNOWLEDGE-PLAN.md` 将在对应阶段开始前创建，当前不建立空壳文档。

## 进度面板

任务执行状态以 [progress/data/progress.json](progress/data/progress.json) 为唯一数据源，由 [progress/index.html](progress/index.html) 动态展示。

在仓库根目录启动零依赖静态服务器：

```powershell
node .\progress\serve.mjs
```

然后访问 `http://127.0.0.1:4173/progress/`。面板使用 `fetch` 读取 JSON，因此不建议直接通过 `file://` 打开 HTML。

更新任务状态时只修改 JSON，不在 HTML 或 Markdown 中维护第二份执行状态。

## 许可证

[Apache License 2.0](LICENSE)
