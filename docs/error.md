# 开发常见错误速查手册

> 记录本项目中反复遇到的坑，每次开发前必读，避免重蹈覆辙。

---

## 一、后端

### 1.1 spring-boot-maven-plugin 只在 web 模块配置

**问题**：在父 POM 中配置 `spring-boot-maven-plugin` 会导致所有子模块（common/security/user…）尝试执行 `repackage`，但库模块没有 main class，构建失败。

**正确做法**：
- 父 POM 中不配置 spring-boot-maven-plugin
- 只在 `youshu-web/pom.xml` 中配置该插件

```xml
<!-- 只在 youshu-web/pom.xml 中 -->
<build>
    <plugins>
        <plugin>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-maven-plugin</artifactId>
        </plugin>
    </plugins>
</build>
```

---

### 1.2 业务模块需要显式依赖 Knife4j

**问题**：新建模块（如 youshu-user）的 Controller 使用 `@Tag` / `@Operation` 注解，但未引入 Knife4j 依赖，编译报错"找不到符号"。

**正确做法**：任何包含 Controller 的模块必须在 `pom.xml` 中添加：

```xml
<dependency>
    <groupId>com.github.xiaoymin</groupId>
    <artifactId>knife4j-openapi3-jakarta-spring-boot-starter</artifactId>
</dependency>
```

---

### 1.3 H2 测试数据库保留字冲突

**问题**：`user` 是 H2 的 SQL 保留关键字。MyBatis-Plus 默认不加引号生成 SQL（`SELECT * FROM user`），H2 报语法错误。

**正确做法**：实体类 `@TableName` 使用反引号包裹表名：

```java
@TableName("`user`")          // ✅ H2 + MySQL 兼容
@TableName("`invite_link`")   // ✅
```

> 原理：MySQL 和 H2（MySQL 兼容模式）都支持反引号引用标识符。

---

### 1.4 测试数据不要硬编码 BCrypt 哈希

**问题**：BCrypt 每次加密使用随机盐值，硬编码的哈希字符串无法匹配任何明文密码。

**错误做法**：
```sql
-- ❌ 这个哈希是另一个时刻生成的，换个环境就跑不通
INSERT INTO user (password_hash) VALUES ('$2a$10$xxxxx');
```

**正确做法**：在 `@BeforeEach` 中使用注入的 `PasswordEncoder` 程序化创建用户：

```java
@Autowired
private PasswordEncoder passwordEncoder;

@BeforeEach
void setUp() {
    String hash = passwordEncoder.encode("test123");
    jdbcTemplate.update("INSERT INTO `user` (password_hash, ...) VALUES (?, ...)", hash);
}
```

---

### 1.5 BusinessException 返回 HTTP 200

**问题**：`GlobalExceptionHandler` 对 `BusinessException` 返回 HTTP 400 等非 200 状态码，但前端统一拦截器期望所有响应都是 HTTP 200，通过 `body.code` 区分成功/失败。

**正确做法**：

```java
@ExceptionHandler(BusinessException.class)
public ResponseEntity<Result<Void>> handleBusinessException(BusinessException e) {
    return ResponseEntity.ok(Result.fail(e.getCode(), e.getMessage()));
    //                    ^^ HTTP 200，业务错误码在 body 中
}
```

> 前端响应拦截器：
> ```js
> if (data.code !== 200) { ElMessage.error(data.message); return Promise.reject(...); }
> ```

---

### 1.6 未认证请求必须返回 401 而非 403

**问题**：Spring Security 默认对未认证用户返回 403，但前端依赖 HTTP 401 触发"登录已过期，请重新登录"逻辑。

**正确做法**：在 `SecurityConfig` 中配置 `AuthenticationEntryPoint` 和 `AccessDeniedHandler`：

```java
.exceptionHandling(ex -> ex
    .authenticationEntryPoint((request, response, authException) -> {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);        // 401
        response.getWriter().write(new ObjectMapper().writeValueAsString(
                Result.unauthorized("请先登录")));
    })
    .accessDeniedHandler((request, response, accessDeniedException) -> {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);           // 403
        response.getWriter().write(new ObjectMapper().writeValueAsString(
                Result.forbidden("没有权限执行此操作")));
    })
)
```

| 场景 | HTTP 状态码 |
|------|:--:|
| 未登录访问任意需认证接口 | **401** |
| 已登录但角色不足（如普通用户访问 admin 接口） | **403** |

---

### 1.7 Maven 多模块先 install 再 test

**问题**：多模块项目中，直接 `mvn test -pl youshu-web` 会因为本地仓库缺少其他模块的 jar 而依赖解析失败。

**正确做法**：

```bash
# 先安装所有模块到本地仓库
mvn install -DskipTests

# 再运行目标模块的测试
mvn test -pl youshu-web -Dtest="XxxTest"
```

---

### 1.8 MyBatis-Plus 分页插件必须配置

**问题**：使用 `Page<T>` 分页查询时，如果不配置 `MybatisPlusInterceptor`，分页不生效（返回全部数据）。

**正确做法**：

```java
@Configuration
public class MyBatisPlusConfig {
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        return interceptor;
    }
}
```

---

### 1.9 JWT Filter 必须设置 Spring Security 上下文

**问题**：只在 `ThreadLocal` 存 userId/role，但未设置 `SecurityContextHolder`，导致 `hasAuthority()` 和 `@PreAuthorize` 不生效。

**正确做法**：

```java
// 除了 UserContext 还要设置 Security 上下文
String authority = "ROLE_" + role;
UsernamePasswordAuthenticationToken authentication =
        new UsernamePasswordAuthenticationToken(userId, null,
                Collections.singletonList(new SimpleGrantedAuthority(authority)));
SecurityContextHolder.getContext().setAuthentication(authentication);

// finally 中清理
SecurityContextHolder.clearContext();
```

---

### 1.10 测试环境禁用 Flyway + DataInitializer

**问题**：V1 Flyway 脚本含 MySQL 特定语法（`ENGINE=InnoDB` / `TINYINT` / `JSON`），H2 无法执行；`DataInitializer` 启动时创建 admin 用户，会与测试数据冲突。

**正确做法**：

```yaml
# application-test.yml
spring:
  flyway:
    enabled: false              # 禁用 Flyway
  sql:
    init:
      mode: always
      schema-locations: classpath:sql/schema-h2.sql   # 用 H2 兼容脚本
```

```java
@Component
@Profile("!test")               // 测试环境不执行
public class DataInitializer implements ApplicationRunner { ... }
```

---

## 二、前端

### 2.1 Axios baseURL 与 Vite 代理保持一致

前端 `baseURL: '/api/v1'`，Vite 代理需将 `/api` 转发到后端 `http://localhost:8080`。

```js
// vite.config.js
server: {
  proxy: {
    '/api': {
      target: 'http://localhost:8080',
      changeOrigin: true,
    }
  }
}
```

---

### 2.2 响应拦截器先判断 code 再取 data

前端统一拦截器逻辑：

```js
// 成功响应：检查业务码
if (data.code !== 200) {
  ElMessage.error(data.message || '请求失败')
  return Promise.reject(new Error(data.message))
}
return data   // ✅ 返回的是 Result 对象，调用方用 .data 取实际数据

// HTTP 错误响应：检查状态码
case 401:
  localStorage.removeItem('token')
  window.location.href = '/login'
  break
```

---

### 2.3 Token 存储与路由守卫

- Token 存在 `localStorage`，key 为 `token`
- 请求拦截器从 `localStorage` 读取并附加到 `Authorization: Bearer xxx`
- 路由守卫：非 `noAuth` 页面无 token → 跳转 `/login`
- 登出时清除 `localStorage` 中 `token` 和 `username`

---

## 三、通用

### 3.1 后端优先，先调试接口再写前端

- 后端接口写完 → Knife4j (`http://localhost:8080/doc.html`) 调试通过
- 确认返回的 JSON 结构与前端期望一致
- 再写前端对接

### 3.2 Flyway 迁移脚本不可修改

已提交的 `V1__init_schema.sql` 等迁移脚本不可修改。表结构变更需新建版本号脚本（如 `V2__add_xxx.sql`）。

### 3.3 跨模块开发检查清单

每次新建或修改业务模块时：

- [ ] pom.xml 添加了 Knife4j 依赖（若有 Controller）
- [ ] pom.xml 添加了 `youshu-security` 依赖（若需要鉴权）
- [ ] `@TableName` 使用了反引号（`\`table_name\``）
- [ ] Controller 在 `com.youshu.xxx.controller` 包下（Spring 扫描路径内）
- [ ] Mapper 在 `com.youshu.xxx.mapper` 包下（`@MapperScan("com.youshu.**.mapper")` 覆盖）
- [ ] `mvn install -DskipTests` 通过后再跑测试
