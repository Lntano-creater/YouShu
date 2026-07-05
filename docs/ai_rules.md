# 有数 (YouShu) — AI 开发规则

> AI 或开发者在开始任何开发工作前，必须先过一遍本文件。

---

## 一、开发前必读文件清单

**收到任何开发任务后，第一步永远是：打开以下文件并理解上下文。**

| 顺序 | 文件 | 读什么 |
|------|------|--------|
| 1 | `docs/project_brief.md` | 项目为什么存在、用户角色、模块总览、核心流程 |
| 2 | `docs/prd.md` | 详细功能清单、数据字段定义、UI 布局、用户流程 |
| 3 | `docs/arch.md` | 技术栈、项目结构、API 规范、数据库命名、Git 规范、测试策略 |
| 4 | `docs/task_plan.md` | 当前在哪个 Phase、具体任务列表、完成标准 |
| 5 | `docs/ai_rules.md` | 本文件，所有必须遵守的约定 |

**不要凭记忆工作，不要跳过这些文件直接写代码。**

---

## 二、必须遵守的约定

### 2.1 代码组织（多模块架构）

- **后端优先**：先写 Controller → Service → Mapper，确保 API 在 Knife4j 可调试，再写前端页面
- **按模块分包**：代码写在对应业务模块下，不要跨模块放

  ```
  youshu-user/    → com.youshu.user（用户+邀请+登录）
  youshu-course/  → com.youshu.course（课程+节次）
  youshu-plan/    → com.youshu.plan（计划+子任务）
  youshu-bill/    → com.youshu.bill（记账+分类+固定支出）
  youshu-ai/      → com.youshu.ai（AI 对话+拆解+分析）
  youshu-common/  → 只放公共类（Result、枚举、异常），不放业务代码
  youshu-web/     → 只有启动类 + 配置文件 + Flyway 脚本，不放业务代码
  ```

- **模块间调用**：只注入对方的 Service 接口，不直接依赖实现类或 Mapper
- **Controller 只做三件事**：接收参数 → 调 Service → 返回 Result 封装
- **Service 放业务逻辑**：校验、计算、组装，不要在 Controller 或 Mapper 里写业务
- **DTO 分离**：请求用 Request DTO，响应用 Response DTO，不要直接暴露 Entity

### 2.2 数据安全（硬性要求）

```
⚠️ 以下规则没有例外：

1. 所有非登录接口必须鉴权（携带 JWT Token）
2. userId 从 JWT 中解析，禁止从请求参数中接收
3. 所有数据查询必须带 userId 过滤
4. 密码必须 bcrypt 加密存储
5. API 返回的错误信息不暴露堆栈/数据库结构
```

### 2.3 接口规范

- 统一前缀：`/api/v1/`
- 统一响应：`Result` 对象（code + message + data）
- 分页响应：`PageResult` 对象（records + total + page + pageSize）
- 资源名用复数：`/courses`、`/plans`、`/bills`
- 正确使用 HTTP 方法：GET 查询、POST 新增、PUT 修改、DELETE 删除、PATCH 部分更新

### 2.4 Git 规范

```
Commit 格式：<type>(<scope>): <subject>

type: feat | fix | docs | style | refactor | perf | test | chore
scope: course | plan | bill | auth | dashboard | ai | docs | config

规则：
- 一个 commit 只做一件事
- 不要跨模块的 commit
- commit 前确保代码能编译通过
- 在 dev 分支开发，main 只放稳定版本
```

### 2.5 测试规范

- **集成测试覆盖核心 API 的关键场景**（正常流程 + 鉴权 + 边界）
- 每个模块完成后补测试
- 重构前先跑测试确认基线
- 测试类在各业务模块的 `src/test/java/com/youshu/{module}/controller/` 下
- 测试方法命名：`should_{预期}_when_{条件}`

### 2.6 数据库变更规范

- 所有 DDL 变更必须通过 **Flyway 迁移脚本**，禁止手动改库
- 脚本位置：`youshu-web/src/main/resources/db/migration/`
- 命名：`V{版本号}__{描述}.sql`（如 `V2__add_user_avatar.sql`）
- 已提交的迁移脚本不可修改（Flyway checksum 校验）

### 2.7 日志规范

- 使用 Lombok `@Slf4j`，不用 `System.out.println`
- 关键操作记录 INFO 日志：登录、创建/删除数据
- 详细调试信息记录 DEBUG 日志
- ❌ 不在日志中打印密码、Token 等敏感信息
- ❌ 异常 catch 后不吞掉，必须 `log.error("描述", e)` 带堆栈

### 2.8 前端规范

- Vue 3 Composition API（`<script setup>`）
- 状态统一走 Pinia Store，不在组件间直接传复杂对象
- API 调用统一走 `src/api/` 下的封装，不要在组件里直接写 axios
- 布局组件和业务组件分开放
- Element Plus 组件按需引入，不要全量注册

### 2.9 AI 功能规范

- Prompt 模板放在 `resources/prompts/`，不要硬编码在 Java 代码里
- AI 调用必须异步（`@Async`），不能阻塞主线程
- 每次 AI 调用记录 token 消耗
- 同一用户 30 秒内相同查询走缓存，不重复调用

---

## 三、边界情况检查清单

开发每个功能时，必须考虑以下情况：

```
□ 数据为空时怎么办？（空状态 UI）
□ 用户输入非法数据时怎么办？（校验 + 错误提示）
□ Token 过期了怎么办？（前端拦截 401，跳转登录）
□ 用户 A 能不能看到用户 B 的数据？（数据隔离）
□ 操作失败了怎么办？（回滚 + 用户友好提示）
□ 网络慢了/断了怎么办？（loading 状态 + 错误重试）
□ 数据量很大时会不会卡？（分页 + 索引）
```

---

## 四、禁止事项

| 禁止 | 原因 |
|------|------|
| ❌ 直接操作 DOM（用 Vue 响应式代替） | 破坏 Vue 的响应式体系 |
| ❌ 前端传 userId 参数 | 安全：userId 从 JWT 解析 |
| ❌ 把明文密码写到日志 | 安全事故 |
| ❌ 在 Controller 里写业务逻辑 | 职责分离 |
| ❌ 绕过 Service 直接在 Controller 调 Mapper | 职责分离 |
| ❌ 一个 commit 跨多个模块 | Git 历史不可追溯 |
| ❌ 跳过架构文档自己发明 API 格式 | 统一规范 |
| ❌ 硬编码配置（用 application.yml） | 环境切换 |

---

## 五、快速参考卡片

### 后端项目结构（Maven 多模块）
```
backend/
├── youshu-common/       → 公共模块（Result、枚举、异常）
├── youshu-security/     → 安全模块（JWT、鉴权）
├── youshu-user/         → 用户领域（登录注册、邀请、个人设置）
├── youshu-course/       → 课程领域（课程 CRUD、节次设置）
├── youshu-plan/         → 计划领域（计划 CRUD、子任务、状态流转）
├── youshu-bill/         → 记账领域（账单、分类、固定支出、统计）
├── youshu-ai/           → AI 领域（LLM 调用、对话、拆解、分析）
└── youshu-web/          → 启动模块（聚合所有、Flyway 脚本、配置）
```

每个业务模块内部结构：
```
com.youshu.{module}/
├── controller/  → API 接口
├── service/     → 业务逻辑（接口 + impl）
├── mapper/      → MyBatis-Plus Mapper
├── entity/      → 数据库实体
└── dto/         → 请求/响应 DTO
```

### 前端项目路径
```
src/
├── api/         → Axios 封装
├── views/       → 页面
├── components/  → 通用组件
├── stores/      → Pinia Store
├── router/      → 路由
└── composables/ → 组合式函数
```

### 关键配置文件
```
youshu-web/src/main/resources/
├── application.yml           → 主配置
├── application-dev.yml       → 开发环境
├── application-prod.yml      → 生产环境
├── db/migration/             → Flyway SQL 脚本
└── prompts/                  → AI Prompt 模板
```
