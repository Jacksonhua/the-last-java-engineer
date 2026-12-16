# 踩坑记录 01：Filter 在 IDEA 正常，部署到 Tomcat 后 `@Autowired` 为 null

案例基线为 Java 8、Spring Boot 2.7.18，并将 WAR 单独部署到外部 Tomcat。

## 问题现象

项目中的 `AuthFilter` 使用 `@Autowired` 注入 `AuthService`：

```java
public class AuthFilter implements Filter {

    @Autowired
    private AuthService authService;

    @Override
    public void doFilter(
            ServletRequest request,
            ServletResponse response,
            FilterChain chain) throws IOException, ServletException {
        authService.checkToken((HttpServletRequest) request);
        chain.doFilter(request, response);
    }
}
```

在 IDEA 中启动项目时请求正常，但将 WAR 单独部署到外部 Tomcat 后，`authService` 为 `null`，请求进入过滤器后出现 `NullPointerException`。

这个现象的关键不在 IDEA 或 Tomcat 本身，而在两套运行方式中 Filter 的创建者不同：

- IDEA 中运行时，Filter 可能由 Spring 创建并完成依赖注入。
- 外部 Tomcat 中，`web.xml`、`@WebFilter` 或 Servlet 容器发现机制可能直接创建 Filter。
- Servlet 容器只负责调用 Filter 的生命周期方法，不会处理 Spring 的 `@Autowired`。

因此，“IDEA 正常、Tomcat 为空”不是环境兼容问题，而是 Filter 没有作为 Spring Bean 被管理。

## 最小复现

用下面的方式声明 Filter 时，`@Autowired` 不应被当作可靠依赖注入：

```java
@WebFilter(urlPatterns = "/api/*")
public class AuthFilter implements Filter {

    @Autowired
    private AuthService authService;
}
```

或在 `web.xml` 中直接声明：

```xml
<filter>
    <filter-name>authFilter</filter-name>
    <filter-class>com.example.web.AuthFilter</filter-class>
</filter>
<filter-mapping>
    <filter-name>authFilter</filter-name>
    <url-pattern>/api/*</url-pattern>
</filter-mapping>
```

这两种方式都由 Servlet 容器实例化 Filter。`@WebFilter` 不是 Spring 注解，`web.xml` 也不负责执行 Spring 依赖注入。只有在容器创建 Filter 后，Spring 恰好又接管了同一个对象时，字段才可能被注入；对象由谁创建取决于启动方式和装配过程。

## 排查方法

先在 Filter 的 `init` 方法中确认对象来源和依赖状态：

```java
@Override
public void init(FilterConfig filterConfig) {
    ServletContext servletContext = filterConfig.getServletContext();
    WebApplicationContext context =
            WebApplicationContextUtils.getWebApplicationContext(servletContext);

    System.out.println("filter instance=" + this);
    System.out.println("spring context=" + context);
    System.out.println("authService=" + authService);
}
```

再检查 Spring 容器中是否存在该 Filter：

```java
Map<String, AuthFilter> filters =
        context.getBeansOfType(AuthFilter.class);
System.out.println("managed filters=" + filters);
```

如果日志中的 Filter 实例不在 `managed filters` 中，基本可以确认它由 Servlet 容器创建，Spring 没有管理它。

同时检查以下配置，避免一个 Filter 被注册两次：

- `web.xml` 中是否直接注册了过滤器类。
- Filter 类上是否同时存在 `@WebFilter`、`@Component` 和编程式注册。
- Spring Boot 是否通过 `FilterRegistrationBean` 注册过一次。
- IDEA 和外部 Tomcat 是否使用了不同的 run configuration 或 WAR 内容。

不要用 `@Autowired(required = false)` 或空值判断来掩盖问题。这样只能让启动继续，真正请求到达时仍会失去鉴权逻辑。

## 修复方案一：Spring Boot 使用 `FilterRegistrationBean`

推荐让 Filter 通过构造器接收依赖，并由 Spring 配置类创建和注册。Filter 类不要再加 `@Component` 或 `@WebFilter`，避免被自动注册后与显式注册形成两个实例：

```java
public class AuthFilter extends OncePerRequestFilter {

    private final AuthService authService;

    public AuthFilter(AuthService authService) {
        this.authService = authService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {
        authService.checkToken(request);
        filterChain.doFilter(request, response);
    }
}
```

```java
@Configuration
public class FilterConfiguration {

    @Bean
    public FilterRegistrationBean<AuthFilter> authFilterRegistration(
            AuthService authService) {
        FilterRegistrationBean<AuthFilter> registration =
                new FilterRegistrationBean<>();
        registration.setName("authFilter");
        registration.setFilter(new AuthFilter(authService));
        registration.addUrlPatterns("/api/*");
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
        return registration;
    }
}
```

这里 Spring 管理的是 `FilterRegistrationBean`，同时把创建 Filter 所需的依赖显式传入。IDEA 中的内嵌 Tomcat 和外部 Tomcat 都会使用同一套注册逻辑。

## 修复方案二：传统 Spring MVC 使用 `DelegatingFilterProxy`

如果项目通过 `web.xml` 部署到外部 Tomcat，并且 Filter 仍是 Spring Bean，可以让 Servlet 容器注册代理，再由代理转发到 Spring Bean：

```xml
<filter>
    <filter-name>authFilter</filter-name>
    <filter-class>
        org.springframework.web.filter.DelegatingFilterProxy
    </filter-class>
    <init-param>
        <param-name>targetBeanName</param-name>
        <param-value>authFilter</param-value>
    </init-param>
</filter>
<filter-mapping>
    <filter-name>authFilter</filter-name>
    <url-pattern>/api/*</url-pattern>
</filter-mapping>
```

目标 Filter 必须由 Spring 容器创建：

```java
@Component("authFilter")
public class AuthFilter extends OncePerRequestFilter {

    private final AuthService authService;

    public AuthFilter(AuthService authService) {
        this.authService = authService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {
        authService.checkToken(request);
        filterChain.doFilter(request, response);
    }
}
```

`DelegatingFilterProxy` 自身由 Tomcat 创建，但实际请求会交给名为 `authFilter` 的 Spring Bean。不要把真正的 Filter 类直接写入 `web.xml`。

## 验证与回归检查

修复后至少验证以下内容：

1. 使用与生产一致的 WAR 构建和外部 Tomcat 版本部署，不能只用 IDEA 内嵌容器验证。
2. 启动日志中 Filter 只创建一次，且 `authService` 不为 `null`。
3. `/api/*` 请求确实经过 Filter，放行路径和白名单路径行为符合预期。
4. 未登录、错误 Token、有效 Token 三类请求均返回预期结果。
5. 检查 `web.xml`、注解和 Spring 配置，确保没有重复注册同类 Filter。

部署到外部 Tomcat 前，可以用下面的清单快速自查：

- Filter 是否由 Spring 创建，或是否通过代理访问 Spring Bean？
- 是否还有 `@WebFilter` 与 Spring 注册同时存在？
- 是否在代码中直接 `new XxxFilter()`？
- `web.xml` 中是否误写了真实 Filter 类？
- IDEA run configuration 和正式 WAR 是否使用相同的部署结构？

根本原则只有一句：Servlet 容器负责创建的对象，Spring 不会自动替它完成依赖注入。需要 Spring 能力时，就让 Spring 注册并管理 Filter，或者通过 `DelegatingFilterProxy` 把调用委托给 Spring Bean。
