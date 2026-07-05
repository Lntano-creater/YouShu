# 有数 (YouShu) — 架构设计文档

> 版本：v1.1 | 最后更新：2026-07-05

---

## 一、项目边界

### 1.1 系统定位

有数 (YouShu) 是一个**单体应用**（Monolithic），前后端分离部署。服务端提供 RESTful API，前端为 SPA（单页应用），AI 能力通过调用第三方大模型 API 实现。后端采用 **Maven 多模块** 按功能领域拆分，提升内聚性和可维护性。

### 1.2 系统不做什么

- 不是分布式系统（不需要微服务、消息队列）
- 不是社交平台（无好友系统、动态流）
- 不是高并发系统（目标用户 < 100 人）
- 没有移动端原生 App

### 1.3 架构总览图

```
 ┌──────────────────────────────────────────────────┐
 │                    浏览器                          │
 │  ┌────────────────────────────────────────────┐  │
 │  │              Vue 3 SPA                      │  │
 │  │  ┌──────┐ ┌──────┐ ┌──────┐ ┌──────┐      │  │
 │  │  │Dashboard│Course │ Plan  │ Bill  │      │  │
 │  │  └──────┘ └──────┘ └──────┘ └──────┘      │  │
 │  │  ┌──────┐                                  │  │
 │  │  │AI Chat│ （悬浮组件）                      │  │
 │  │  └──────┘                                  │  │
 │  │  Pinia (状态)  +  Vue Router (路由)         │  │
 │  └────────────────────────────────────────────┘  │
 └──────────────────────┬───────────────────────────┘
                        │ HTTP/REST + JWT
                        ▼
 ┌──────────────────────────────────────────────────┐
 │         Spring Boot 3.x (Maven 多模块)            │
 │  ┌────────────────────────────────────────────┐  │
 │  │              youshu-web (启动 + 聚合)       │  │
 │  │   YoushuApplication.java                   │  │
 │  │   依赖所有业务模块                           │  │
 │  ├────────────────────────────────────────────┤  │
 │  │  youshu-ai    youshu-bill  youshu-plan     │  │
 │  │  youshu-course  youshu-user                │  │
 │  │          youshu-security                   │  │
 │  │          youshu-common                     │  │
 │  └────────────────────────────────────────────┘  │
 │                        │                         │
 │         ┌──────────────┼──────────────┐          │
 │         ▼              ▼              ▼          │
 │    ┌─────────┐  ┌──────────┐  ┌──────────┐     │
 │    │  MySQL   │  │  Redis   │  │  LLM API │     │
 │    │ 数据库   │  │ (Phase 2)│  │(OpenAI格式)│    │
 │    └─────────┘  └──────────┘  └──────────┘     │
 └──────────────────────────────────────────────────┘
```

---

## 二、技术栈明细

### 2.1 前端

| 技术 | 版本 | 用途 |
|------|------|------|
| Vue | 3.x | 前端框架 |
| Vite | 5.x | 构建工具 |
| Vue Router | 4.x | 前端路由 |
| Pinia | 2.x | 状态管理 |
| Element Plus | 2.x | UI 组件库 |
| Tailwind CSS | 3.x | 原子化 CSS |
| Axios | 1.x | HTTP 请求 |
| Day.js | 1.x | 日期处理 |
| ECharts | 5.x | 数据可视化图表 |

### 2.2 后端

| 技术 | 版本 | 用途 |
|------|------|------|
| Java | 17 (LTS) | 运行环境 |
| Spring Boot | 3.x | 后端框架 |
| Spring Security | 6.x | 安全框架 + 鉴权 |
| Spring MVC | — | REST 接口层 |
| MyBatis-Plus | 3.5.x | ORM |
| MySQL | 8.x | 关系数据库 |
| Flyway | 9.x | 数据库版本迁移 |
| Redis | 7.x | 缓存/限流（Phase 2） |
| Maven | 3.x | 构建管理 + 多模块 |
| Lombok | 1.x | 简化 Java 代码 |
| Knife4j | 4.x | API 文档 |
| Hutool | 5.x | Java 工具集 |
| Validation | — | 参数校验 |
| JWT (jjwt) | 0.12.x | Token 鉴权 |
| SLF4J + Logback | — | 日志框架（Spring Boot 默认） |

### 2.3 AI 集成

| 项目 | 说明 |
|------|------|
| 调用方式 | 后端 HttpClient 直接调用，OpenAI API 兼容格式 |
| 模型 | 可配置切换（如 DeepSeek、通义千问、GPT 等） |
| Prompt 管理 | 模板文件外置于 `resources/prompts/` |
| 调用策略 | `@Async` 异步调用，避免阻塞 |
| 限流 | Phase 2 用 Redis 做每用户每日调用次数限制 |

---

## 三、项目结构（Maven 多模块）

### 3.1 模块总览

```
youshu/
├── frontend/                            # Vue 3 前端项目
│   ├── public/
│   ├── src/
│   │   ├── api/                         # Axios 封装 + API 模块
│   │   │   ├── index.js                 # Axios 实例 + 拦截器
│   │   │   ├── auth.js
│   │   │   ├── course.js
│   │   │   ├── plan.js
│   │   │   └── bill.js
│   │   ├── assets/                      # 静态资源
│   │   ├── components/                  # 通用组件
│   │   │   ├── layout/                  # Sidebar、Header
│   │   │   ├── ai/                      # AI 小助手组件
│   │   │   └── common/
│   │   ├── composables/                 # Vue Hooks
│   │   ├── router/
│   │   │   └── index.js
│   │   ├── stores/                      # Pinia Store
│   │   │   ├── user.js
│   │   │   ├── course.js
│   │   │   ├── plan.js
│   │   │   └── bill.js
│   │   ├── views/                       # 页面
│   │   │   ├── Dashboard.vue
│   │   │   ├── Course.vue
│   │   │   ├── Plan.vue
│   │   │   ├── Bill.vue
│   │   │   ├── Settings.vue
│   │   │   ├── Login.vue
│   │   │   └── Register.vue
│   │   ├── App.vue
│   │   └── main.js
│   ├── index.html
│   ├── vite.config.js
│   ├── tailwind.config.js
│   └── package.json
│
├── backend/                             # Maven 多模块后端
│   ├── pom.xml                          # 父 POM（依赖版本管理）
│   │
│   ├── youshu-common/                   # 公共模块（所有模块依赖它）
│   │   └── src/main/java/com/youshu/common/
│   │       ├── Result.java              # 统一响应
│   │       ├── PageResult.java          # 分页响应
│   │       ├── GlobalExceptionHandler.java
│   │       ├── exception/               # 自定义异常
│   │       │   ├── BusinessException.java
│   │       │   └── UnauthorizedException.java
│   │       └── enums/                   # 公共枚举
│   │           ├── Importance.java
│   │           ├── PlanStatus.java
│   │           └── WeekType.java
│   │
│   ├── youshu-security/                 # 安全模块
│   │   └── src/main/java/com/youshu/security/
│   │       ├── JwtTokenProvider.java
│   │       ├── JwtAuthenticationFilter.java
│   │       └── UserDetailsServiceImpl.java
│   │
│   ├── youshu-user/                     # 用户领域
│   │   └── src/main/java/com/youshu/user/
│   │       ├── controller/
│   │       │   ├── AuthController.java
│   │       │   ├── InviteController.java
│   │       │   └── UserController.java
│   │       ├── service/
│   │       ├── mapper/
│   │       ├── entity/
│   │       │   ├── User.java
│   │       │   └── InviteLink.java
│   │       └── dto/
│   │
│   ├── youshu-course/                   # 课程领域
│   │   └── src/main/java/com/youshu/course/
│   │       ├── controller/
│   │       │   ├── CourseController.java
│   │       │   └── PeriodSettingController.java
│   │       ├── service/
│   │       ├── mapper/
│   │       ├── entity/
│   │       │   ├── Course.java
│   │       │   └── PeriodSetting.java
│   │       └── dto/
│   │
│   ├── youshu-plan/                     # 计划领域
│   │   └── src/main/java/com/youshu/plan/
│   │       ├── controller/
│   │       │   └── PlanController.java
│   │       ├── service/
│   │       ├── mapper/
│   │       ├── entity/
│   │       │   ├── Plan.java
│   │       │   └── SubTask.java
│   │       └── dto/
│   │
│   ├── youshu-bill/                     # 记账领域
│   │   └── src/main/java/com/youshu/bill/
│   │       ├── controller/
│   │       │   ├── BillController.java
│   │       │   ├── CategoryController.java
│   │       │   └── FixedExpenseController.java
│   │       ├── service/
│   │       ├── mapper/
│   │       ├── entity/
│   │       │   ├── Bill.java
│   │       │   ├── Category.java
│   │       │   └── FixedExpense.java
│   │       └── dto/
│   │
│   ├── youshu-ai/                       # AI 领域
│   │   └── src/main/java/com/youshu/ai/
│   │       ├── controller/
│   │       │   └── AiController.java
│   │       ├── service/
│   │       │   └── AiService.java
│   │       ├── config/
│   │       │   └── AiApiConfig.java     # LLM endpoint 配置
│   │       └── common/
│   │           └── AiTokenCounter.java
│   │
│   └── youshu-web/                      # 启动模块（聚合模块）
│       └── src/main/
│           ├── java/com/youshu/
│           │   └── YoushuApplication.java
│           └── resources/
│               ├── application.yml             # 主配置
│               ├── application-dev.yml
│               ├── application-prod.yml
│               ├── db/migration/               # Flyway SQL 脚本
│               └── prompts/                    # AI Prompt 模板
│                   ├── dashboard-advice.txt
│                   ├── task-decompose.txt
│                   └── consume-analysis.txt
│
├── docs/                                # 项目文档
│   ├── project_brief.md
│   ├── prd.md
│   ├── arch.md
│   ├── task_plan.md
│   └── ai_rules.md
│
├── .gitignore
└── README.md
```

### 3.2 模块依赖关系

```
youshu-common          ← 所有模块都依赖它
     ↑
youshu-security        ← 依赖 common
     ↑
youshu-user            ← 依赖 common + security
     ↑
┌────┼────┬────────┐
│    │    │        │
│    │    ▼        ▼
│    │  youshu-bill  youshu-ai
│    │    │          │
│    │    │          └── 依赖 bill（查账单数据）
│    │    │
│    ▼    ▼
│  youshu-course
│       │
│       ▼
│  youshu-plan         ← 依赖 course（关联课程）
│
└── youshu-web         ← 聚合所有模块，只有它含启动类
```

**依赖规则：**
- `youshu-web` 依赖所有业务模块（聚合），是唯一的启动入口
- 业务模块间可以依赖（如 `youshu-plan` 依赖 `youshu-course`），但只注入 Service 接口，不直接依赖实现类
- `youshu-common` 不放任何业务 Entity 或 Mapper，只放纯公共代码

### 3.3 父 POM 依赖管理

父 POM (`backend/pom.xml`) 在 `<dependencyManagement>` 中统一管理所有依赖版本：

```xml
<groupId>com.youshu</groupId>
<artifactId>youshu-parent</artifactId>
<packaging>pom</packaging>

<modules>
    <module>youshu-common</module>
    <module>youshu-security</module>
    <module>youshu-user</module>
    <module>youshu-course</module>
    <module>youshu-plan</module>
    <module>youshu-bill</module>
    <module>youshu-ai</module>
    <module>youshu-web</module>
</modules>
```

子模块 `pom.xml` 只声明依赖，不写版本号（版本由父 POM 统一控制）。

### 3.4 模块职责边界

| 模块 | 包含 | 不包含 |
|------|------|--------|
| `youshu-common` | Result、PageResult、枚举、基础异常类、基础工具类 | 任何业务 Entity/Mapper/Service |
| `youshu-security` | JWT 生成/验证、Filter、Spring Security 配置 | 用户登录逻辑（属于 user 模块） |
| `youshu-user` | User CRUD、登录注册、邀请链接管理、密码修改、头像 | 其他模块的业务数据 |
| `youshu-course` | Course CRUD、节次设置、课表查询 | 计划的关联课程（由 plan 模块跨模块调用） |
| `youshu-plan` | Plan CRUD、子任务、状态流转、归档 | 课程数据（只读接口调用） |
| `youshu-bill` | Bill CRUD、分类、固定支出、统计、定时任务 | 用户数据（只读接口调用） |
| `youshu-ai` | LLM 调用、Prompt 管理、意图识别、对话接口 | 直接操作其他模块的数据（通过 Service 接口调用） |
| `youshu-web` | 启动类、全局配置、Flyway 脚本、application.yml | 任何业务代码 |

---

## 四、前后端边界约定

### 4.1 通信协议

- 协议：HTTP/HTTPS
- 数据格式：JSON
- 字符编码：UTF-8

### 4.2 API 统一响应格式

**成功响应：**
```json
{
  "code": 200,
  "message": "success",
  "data": { ... }
}
```

**分页响应：**
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "records": [...],
    "total": 100,
    "page": 1,
    "pageSize": 20
  }
}
```

**错误响应：**
```json
{
  "code": 400,
  "message": "课程名称不能为空",
  "data": null
}
```

### 4.3 HTTP 状态码约定

| code | 含义 | 场景 |
|------|------|------|
| 200 | 成功 | 正常响应 |
| 400 | 请求参数错误 | 字段校验失败 |
| 401 | 未认证 | Token 缺失/过期/无效 |
| 403 | 无权限 | 非管理员访问管理接口 |
| 404 | 资源不存在 | ID 对应的数据不存在 |
| 429 | 请求过多 | AI 调用超限（Phase 2） |
| 500 | 服务器错误 | 未知异常 |

### 4.4 API 路径规范

统一前缀 `/api/v1/`，资源名用复数名词，RESTful 风格：

| 方法 | 路径 | 说明 | Phase |
|------|------|------|-------|
| POST | `/api/v1/auth/login` | 登录 | P1 |
| POST | `/api/v1/auth/register` | 注册 | P1 |
| GET | `/api/v1/invites` | 邀请链接列表（管理员） | P1 |
| POST | `/api/v1/invites` | 生成邀请链接（管理员） | P1 |
| GET | `/api/v1/invites/validate/{code}` | 验证邀请链接 | P1 |
| GET | `/api/v1/courses` | 课程列表 | P1 |
| POST | `/api/v1/courses` | 添加课程 | P1 |
| PUT | `/api/v1/courses/{id}` | 更新课程 | P1 |
| DELETE | `/api/v1/courses/{id}` | 删除课程 | P1 |
| GET | `/api/v1/period-settings` | 节次设置列表 | P1 |
| PUT | `/api/v1/period-settings` | 批量更新节次设置 | P1 |
| GET | `/api/v1/plans` | 计划列表 | P1 |
| POST | `/api/v1/plans` | 创建计划 | P1 |
| PUT | `/api/v1/plans/{id}` | 更新计划 | P1 |
| DELETE | `/api/v1/plans/{id}` | 删除计划 | P1 |
| PATCH | `/api/v1/plans/{id}/status` | 更新计划状态 | P1 |
| GET | `/api/v1/plans/archived` | 已归档计划 | P1 |
| POST | `/api/v1/plans/{id}/subtasks` | 添加子任务 | P1 |
| PATCH | `/api/v1/subtasks/{id}/toggle` | 勾选/取消子任务 | P1 |
| DELETE | `/api/v1/subtasks/{id}` | 删除子任务 | P1 |
| GET | `/api/v1/bills` | 账单列表 | P1 |
| POST | `/api/v1/bills` | 记一笔 | P1 |
| PUT | `/api/v1/bills/{id}` | 更新账单 | P1 |
| DELETE | `/api/v1/bills/{id}` | 删除账单 | P1 |
| GET | `/api/v1/bills/stats` | 月/周统计 | P1 |
| GET | `/api/v1/categories` | 分类列表 | P1 |
| POST | `/api/v1/categories` | 添加自定义分类 | P1 |
| DELETE | `/api/v1/categories/{id}` | 删除自定义分类 | P1 |
| GET | `/api/v1/fixed-expenses` | 固定支出列表 | P1 |
| POST | `/api/v1/fixed-expenses` | 添加固定支出 | P1 |
| PUT | `/api/v1/fixed-expenses/{id}` | 更新固定支出 | P1 |
| PATCH | `/api/v1/fixed-expenses/{id}/toggle` | 启用/暂停固定支出 | P1 |
| DELETE | `/api/v1/fixed-expenses/{id}` | 删除固定支出 | P1 |
| GET | `/api/v1/user/profile` | 获取个人信息 | P1 |
| PUT | `/api/v1/user/profile` | 更新个人信息 | P1 |
| PUT | `/api/v1/user/password` | 修改密码 | P1 |
| POST | `/api/v1/user/avatar` | 上传头像 | P1 |
| POST | `/api/v1/ai/chat` | AI 对话 | P2 |
| POST | `/api/v1/ai/chat/stream` | AI 流式对话 | P2 |

### 4.5 鉴权流程

```
用户登录 → 后端验证用户名密码
         → 生成 JWT Token（含 userId + role + 过期时间）
         → 返回 Token 给前端
         → 前端存入 localStorage
         → 后续请求在 Header 中携带：Authorization: Bearer <token>
         → 后端 JwtAuthenticationFilter 拦截验证
         → 从 Token 中解析 userId，注入请求上下文
```

- Token 有效期：7 天
- Token 刷新策略：暂不实现（Phase 2 考虑 Refresh Token）
- 登出：前端清除 localStorage，Phase 2 可用 Redis 黑名单

### 4.6 数据隔离

所有数据访问以 `user_id` 做隔离。Controller 层从 JWT 中获取 userId，**禁止前端传递 userId 参数**，防止横向越权。

---

## 五、数据库设计原则

### 5.1 命名规范

| 对象 | 规范 | 示例 |
|------|------|------|
| 表名 | 小写+下划线，单数 | `user`, `course`, `plan` |
| 字段名 | 小写+下划线 | `user_id`, `created_at` |
| 主键 | `id`，自增 BIGINT | — |
| 索引 | `idx_表名_字段名` | `idx_course_user_id` |
| 唯一约束 | `uk_表名_字段名` | `uk_user_username` |

### 5.2 必备字段

每张表都必须包含：
- `id` BIGINT AUTO_INCREMENT PRIMARY KEY
- `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
- 需要更新的表增加 `updated_at` DATETIME DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP

### 5.3 完整表清单

| 表名 | 对应实体 | 所属模块 |
|------|---------|---------|
| `user` | User | youshu-user |
| `invite_link` | InviteLink | youshu-user |
| `course` | Course | youshu-course |
| `period_setting` | PeriodSetting | youshu-course |
| `plan` | Plan | youshu-plan |
| `sub_task` | SubTask | youshu-plan |
| `bill` | Bill | youshu-bill |
| `category` | Category | youshu-bill |
| `fixed_expense` | FixedExpense | youshu-bill |

---

## 六、数据库迁移策略

### 6.1 工具选择

使用 **Flyway** 进行数据库版本化迁移。Spring Boot 3.x 自带 Flyway 自动配置。

### 6.2 迁移脚本规范

- 脚本位置：`youshu-web/src/main/resources/db/migration/`
- 命名格式：`V{版本号}__{描述}.sql`

```
db/migration/
├── V1__init_schema.sql          # 初始化所有表
├── V2__add_user_avatar.sql      # 后续变更示例
└── ...
```

### 6.3 使用规则

- 所有 DDL 变更必须通过 Flyway 脚本执行，禁止手动改库
- 脚本一旦提交到版本库，**不可修改**（Flyway 有 checksum 校验）
- 需要改表结构时，新增一个版本脚本（如 `V3__alter_xxx.sql`）
- 本地开发环境 Flyway 启动时自动执行迁移

---

## 七、关键机制设计

### 7.1 固定支出自动生成

**触发机制：定时任务 + 登录兜底（C 方案）**

```
方式一：定时任务（主力）
  @Scheduled(cron = "0 10 0 * * ?")  // 每天 00:10
  → 查询所有启用状态的 FixedExpense
  → 筛选 day_of_month 匹配今天的
  → 去重检查（fixed_expense_id + date + user_id）
  → 生成 Bill 记录（source = AUTO）

方式二：登录兜底（防遗漏）
  用户登录成功
  → 检查当前月份是否有该用户 AUTO 来源账单
  → 如果没有 → 补生成本月应生成的固定支出账单
  → 去重保护，避免重复
```

### 7.2 上课提醒

- Phase 1：纯前端实现。浏览器端读取今日课程列表，用 `setInterval` 或 `setTimeout` 在课前触发 [`Notification API`](https://developer.mozilla.org/en-US/docs/Web/API/Notification)
- 用户首次使用时浏览器弹出通知权限请求
- 不需要后端定时任务参与
- Phase 3 可考虑用 Service Worker 增强后台提醒

### 7.3 学期切换

- 切换范围：**仅在课程表模块**。课程表页面顶部有学期下拉选择器
- 计划和记账**不做学期隔离**（所有数据跨学期可见）
- 课程按 `semester` 字段过滤，切换学期后课表视图刷新
- 默认显示当前学期（根据当前日期推断）
- Dashboard 今日课程卡片跟随课程表模块的学期选择

---

## 八、测试策略

### 8.1 总体策略

采用 **API 集成测试为主** 的策略：
- 对每个模块的核心 API 写集成测试（Controller → Service → Mapper → DB 全链路）
- 测试环境使用 H2 内存数据库，不污染开发/生产库

### 8.2 测试范围

| 层级 | 是否测试 | 理由 |
|------|---------|------|
| Controller（集成测试） | ✅ 核心场景 | 覆盖真实调用链路，投入产出比最高 |
| Service（单元测试） | ❌ 不强制 | 需要大量 Mock，维护成本高 |
| Mapper | ❌ 不测 | MyBatis-Plus 自带，集成测试覆盖 |
| 前端 | ❌ 不测 | 单人开发，手动验证 |

### 8.3 集成测试规范

技术栈：Spring Boot Test + MockMvc + H2 + JUnit 5

测试目录（在各业务模块下）：
```
youshu-course/src/test/java/com/youshu/course/controller/
├── CourseControllerTest.java
└── PeriodSettingControllerTest.java

youshu-plan/src/test/java/com/youshu/plan/controller/
└── PlanControllerTest.java
```

命名：`should_{预期}_when_{条件}`，测试类 `@Transactional` + `@Rollback` 自动回滚。

### 8.4 测试执行时机

- 每完成一个模块的 API，运行对应测试类确认通过
- 重构前运行全部测试确保基线正常
- 当前阶段手动执行（不配 CI/CD）

---

## 九、日志规范

### 9.1 日志框架

Spring Boot 默认 `SLF4J + Logback`，无需额外配置。

### 9.2 日志级别

| 环境 | 默认级别 | 说明 |
|------|---------|------|
| dev | DEBUG | 开发调试，打印 SQL、请求参数 |
| prod | INFO | 产生环境，关键操作记录 |

### 9.3 日志约定

```java
// ✅ 正确：使用 Lombok @Slf4j
@Slf4j
@Service
public class CourseService {
    public void addCourse(CourseDTO dto) {
        log.info("添加课程: userId={}, courseName={}", userId, dto.getName());
        // ...
        log.debug("课程详情: {}", course);
    }
}
```

- ❌ 不在日志中打印密码、Token、身份证号等敏感信息
- ❌ 不用 `System.out.println`
- ✅ 异常必须带堆栈：`log.error("操作失败", e)`

---

## 十、环境与部署

### 10.1 环境划分

| 环境 | 配置 | 用途 |
|------|------|------|
| dev | application-dev.yml | 本地开发 |
| prod | application-prod.yml | 生产部署 |

### 10.2 部署方案（Phase 4 确定）

初步方案：
- 前端：Nginx 静态文件托管
- 后端：jar 包部署或 Docker 容器，systemd 进程守护
- 数据库：MySQL 8 独立部署
- 域名/服务器：待定

---

## 十一、Git 规范

### 11.1 Commit Message 格式

遵循 **Conventional Commits**：

```
<type>(<scope>): <subject>

# 示例
feat(course): 添加课程 CRUD 接口
fix(plan): 修复截止日期时区问题
docs: 更新 PRD 文档
refactor(bill): 重构账单统计逻辑
```

| type | 说明 |
|------|------|
| feat | 新功能 |
| fix | Bug 修复 |
| docs | 文档变更 |
| style | 代码格式 |
| refactor | 重构 |
| perf | 性能优化 |
| test | 测试相关 |
| chore | 构建/工具/依赖 |

### 11.2 分支策略

```
main ───────────────────── ● 稳定
  │
  └── dev ────●──●──●──●── 开发
```

- 单人开发直接在 dev 上 commit
- 一个 commit 只做一件事，不跨模块
- commit 前自测通过

---

## 十二、安全设计

### 12.1 必须实现

| 措施 | 说明 | 阶段 |
|------|------|------|
| 密码哈希 | bcrypt 加密存储 | Phase 1 |
| JWT 鉴权 | 非公开 API 必须 Token | Phase 1 |
| 数据隔离 | user_id 强制过滤 | Phase 1 |
| 参数校验 | Controller 拦截非法参数 | Phase 1 |
| SQL 注入防护 | MyBatis-Plus 参数化查询 | Phase 1 |
| CORS 配置 | 仅允许指定来源 | Phase 1 |
| AI 调用限流 | 每用户每日上限 | Phase 2 |
| XSS 过滤 | 用户输入过滤 | Phase 4 |
| HTTPS | 生产强制 | Phase 4 |

### 12.2 暂不实现

- CSRF Token（前后端分离 + JWT 天然免疫）
- 日志审计系统
- 敏感操作二次验证

---

## 十三、关键设计决策记录

| 决策 | 选择 | 理由 |
|------|------|------|
| 架构风格 | 单体应用 | 单人开发，用户 < 100 |
| 后端拆分 | Maven 多模块按功能领域 | 职责清晰、可独立测试、扩展不改其他模块 |
| 前后端关系 | 分离部署 | 独立开发部署、SPA 体验好 |
| 仓库策略 | Monorepo | 单人开发最方便 |
| ORM | MyBatis-Plus | SQL 完全控制力，Java 生态主流 |
| 数据库迁移 | Flyway | Spring Boot 原生支持，版本化管理 |
| AI 集成 | 直接 HTTP 调 API | OpenAI 格式兼容多数模型 |
| 鉴权 | JWT 无状态 | 无 Session 开销 |
| 文档工具 | Knife4j | 自动生成 API 文档 |
| 测试策略 | API 集成测试为主 | 投入产出比最高 |
| 日志框架 | SLF4J + Logback | Spring Boot 默认，够用 |
