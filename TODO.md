# TODO - M0 收口

> 当前决定：先完成 M0 并作为一次性里程碑例外提交；M1 开始按 Task 拆分，一 Task 一分支。

## 当前状态

- 分支：`phase-0-foundation`
- 当前提交：CI 提交 `ci: use checkout v7 for sha256 repository`
- Task 1-4：已完成独立审查。
- M0 的 8 项任务已完成；最终全分支审查尚待执行。
- `JAVA_HOME` 已在机器环境变量中设置为 `C:\Program Files\Java\jdk-1.8`，但当前 Codex 工具进程可能未继承，需要由验证脚本从 Machine 级环境读取。

## M0 收口步骤

- [x] 完成 Task 4 独立审查。
- [x] 修复跨平台检测：不要只依赖 `$env:OS`，改用运行时平台判断。
- [x] 修复 `JAVA_HOME` 回退：依次检查 Process、Machine、已有 `javac` 和已知 JDK 8 路径。
- [x] 重新运行 `scripts/verify-phase0.ps1`。
- [x] 重新运行 390px 和 1440px 进度面板审计。
- [x] 对整个 M0 分支执行最终独立审查。
- [x] 提交当前治理文档和本 TODO。
- [ ] 人工选择 M0 的最终整合方式：本地合并、推送 PR、保留分支或丢弃。

## M1 拆分顺序

从 M1 开始，每个 Task 从最新 `origin/main` 创建独立分支：

1. `feat/phase1-common-exception`
2. `feat/phase1-common-web`
3. `feat/phase1-starter-web`
4. `test/phase1-response-contract`

每个 Task 完成、测试、主 Agent 审查和推送后停止，等待人工批准。

## 外部收口状态

- [x] 配置 Git remote `origin`：`Jacksonhua/the-last-java-engineer.git`。
- [ ] 推送后实际运行 GitHub Actions，确认 Temurin Java 8。
- [ ] 验证 `actions/checkout@v7` 对 SHA-256 仓库的兼容修复：等待推送后的 GitHub Actions 托管运行确认。
- [ ] 决定后台进度服务器是否保留。当前地址：`http://127.0.0.1:4173/progress/`，PID `20520`。
