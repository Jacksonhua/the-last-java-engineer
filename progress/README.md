# 项目进度面板

`index.html` 只负责展示，所有任务状态来自 `data/progress.json`。

## 本地运行

在仓库根目录执行：

```powershell
node .\progress\serve.mjs
```

访问 `http://127.0.0.1:4173/progress/`。

## 更新规则

- 修改 JSON 后刷新页面。
- `done` 只能用于已满足验收标准的任务。
- `blocked` 任务必须填写 `note`。
- 不把百分比写入 JSON；面板根据任务自动计算。
- 不修改 HTML 中的状态数据。

## 数据结构

任务必须包含：

```json
{
  "id": "M0-01",
  "title": "任务标题",
  "status": "todo",
  "priority": "P0",
  "type": "docs",
  "updatedAt": "2026-12-12"
}
```

里程碑必须包含 `id`、`name`、`stage`、`summary`、`exitCriteria` 和 `tasks`。

## 布局审计

服务器运行时，可以用无头 Edge 验证实际设备视口并生成截图：

```powershell
node .\progress\audit.mjs 390 844
node .\progress\audit.mjs 1440 1000
```

脚本输出 `innerWidth`、`clientWidth`、`scrollWidth` 和越界元素。页面级横向溢出会使命令返回非零状态。
