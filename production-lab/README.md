# Production Lab

Production Lab 是 The Last Java Engineer 的一等内容模块，用于记录可复现、可定位、可验证的生产故障案例。它不属于 Framework 的 Maven 反应堆，也不把案例正文堆放在 `docs/` 中。

## 案例目录

| 编号 | 案例 | 文件 |
| --- | --- | --- |
| 01 | Filter 在 IDEA 正常，部署到 Tomcat 后 `@Autowired` 为 null | [001-filter-autowired-null-in-external-tomcat.md](cases/001-filter-autowired-null-in-external-tomcat.md) |
| 02 | 数据库密码轮换未通知，`java -jar` 应用出现 socket 耗尽 | [002-database-password-rotation-socket-exhaustion.md](cases/002-database-password-rotation-socket-exhaustion.md) |
| 03 | Controller 返回 String，响应体加密后长度被截断 | [003-response-encryption-content-length-truncation.md](cases/003-response-encryption-content-length-truncation.md) |

## 目录约定

- 一个案例一个文件，统一存放在 `cases/` 目录。
- 文件名使用 `NNN-kebab-case.md`，编号按案例加入顺序递增。
- 每个案例文件必须自包含现象、最小复现、根因、修复和验证方式。
- 本文件只维护案例索引、模块边界和写作约定，不承载单个案例正文。
- Production Lab 是独立内容模块，不得成为 Framework 的 Maven 子模块。
