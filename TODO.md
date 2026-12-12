# TODO - 下一步

> 只保留尚未完成的工作。完成或取消的任务立即删除；权威状态和历史由 `progress/data/progress.json` 与 Git 保存。

## M1 垂直切片

- [ ] `feat/phase1-common-exception`：实现 `ErrorCode`、`ApiException`、`ErrorCodeResolver`。
- [ ] `feat/phase1-common-web`：实现 `ApiResponse<T>`、`@SkipApiResponse`。
- [ ] `feat/phase1-starter-web`：实现统一响应 Advice、异常转换、TraceId 和 Response Mode。
- [ ] `test/phase1-response-contract`：覆盖 STANDARD、FIXED_200、OFF、排除规则和外部消费。

## 待并入对应 Task

- [ ] 在 README 补充手动启动 `sample-web` 和调用 `/api/health` 的步骤。
- [ ] 在外部 consumer 验证中明确断言 Spring Boot `2.7.18`。
- [ ] 为 `spring-boot-maven-plugin` 的 repackage execution 增加明确 ID。

## 环境清理

- [ ] 决定是否停止当前进度面板服务器：`http://127.0.0.1:4173/progress/`，PID `20520`。
