# Use java-legacy-dependencies as the public BOM

The project keeps a two-artifact Spring Boot-style model: `java-legacy-dependencies` is an independently importable BOM, and `java-legacy-parent` inherits it to add build rules. This removes the separate `java-legacy-bom` artifact, keeps the familiar `dependencies` terminology, and avoids duplicate version-management layers.
