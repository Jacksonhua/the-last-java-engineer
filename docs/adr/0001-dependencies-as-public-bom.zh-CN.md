# 使用 `java-legacy-dependencies` 作为公共 BOM

项目保持由两个构件组成的 Spring Boot 风格模型：`java-legacy-dependencies` 是可独立导入的 BOM，`java-legacy-parent` 继承它以添加构建规则。这样移除了单独的 `java-legacy-bom` 构件，保留熟悉的 `dependencies` 术语，并避免重复的版本管理层。

> 本文是上方英文 ADR 的中文同步版本。
