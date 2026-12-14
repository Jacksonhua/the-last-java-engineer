# Sample Web

该示例只通过 `starter-web` 使用框架能力，不直接声明 Spring MVC 依赖。

```powershell
.\mvnw.cmd -pl framework/java-legacy-samples/sample-web -am install -DskipTests
.\mvnw.cmd -f framework/java-legacy-samples/sample-web/pom.xml spring-boot:run
```

```powershell
Invoke-RestMethod http://127.0.0.1:8080/api/health
```

STANDARD 模式默认启用。把 `java-legacy.web.response.mode` 设置为 `FIXED_200` 或 `OFF` 可切换行为。
