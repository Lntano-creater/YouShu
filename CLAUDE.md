# CLAUDE.md — 有数 (YouShu)

> 本文件是 AI 助手在此项目中的工作入口。每次新会话开始时，请先按下方指引定位上下文。

---

## 项目简介

**有数 (YouShu)** — 面向大学生的 AI 辅助日常管理平台。

整合 **课程表 + 分级计划看板 + 记账** 三大模块，以统一 Dashboard + AI 对话悬浮助手为交互中枢。课有数、事有数、钱有数。

技术栈：**Vue 3 + Vite**（前端） + **Spring Boot 3.x / Java 17 / Maven 多模块**（后端） + **MySQL + Flyway**（数据库） + **大模型 API**（AI，Phase 2）。

---

## 必读文档

收到任何开发任务，请先阅读以下文件理解全貌：

| 顺序 | 文件 | 内容 |
|------|------|------|
| 1 | `docs/project_brief.md` | 项目立项：为什么存在、用户角色、模块总览、核心流程 |
| 2 | `docs/prd.md` | 产品需求文档：功能清单（必须有/延后/不做）、UI 布局、用户流程、数据字段 |
| 3 | `docs/arch.md` | 架构设计：技术栈细节、项目结构、API 设计、数据库命名、测试策略、Git 规范 |
| 4 | `docs/task_plan.md` | 开发规划：4 个 Phase 的任务列表与完成标准 |
| 5 | `docs/ai_rules.md` | 开发规则：必守约定、边界检查清单、禁止事项 |
| 6 | `docs/error.md` | 🔴 **开发常见错误速查手册 — 每次开发前必读，避免重蹈覆辙** |

---

## 🔴 强制技能使用规则

> AI 助手必须在开发任务的设计阶段调用对应技能。实现阶段直接执行，不走复杂审查流程。

### 设计阶段（必须）

| 步骤 | 调用技能 | 何时 |
|------|---------|------|
| 1. 方案设计 | `Skill("superpowers:brainstorming")` | 写任何代码之前，确定需求、方案、边界 |
| 2. 编写计划 | `Skill("superpowers:writing-plans")` | 方案确定后，输出任务列表和实现计划 |

### 实现阶段（直接执行）

设计方案经用户确认后，**直接按任务顺序实现，不需要额外技能**：
- 按顺序写代码，每个任务：写代码 → 编译/运行 → 通过 → commit
- 后端每个模块完成后补集成测试（Spring Boot Test + MockMvc + H2）
- 前端视觉组件开发前可调用 `Skill("frontend-design")` 做视觉设计

### 调试 / 修 Bug

| 步骤 | 调用技能 | 何时 |
|------|---------|------|
| 1. 系统排查 | `Skill("superpowers:systematic-debugging")` | 接到 bug 报告后，先走排查流程 |

---

## 当前开发阶段

**Phase 1：MVP 核心闭环**（详见 `docs/task_plan.md` 第一节）

Phase 1 不包含 AI 功能。目标是：一个用户能注册登录，完整使用课程表、计划看板、记账三个模块，Dashboard 看到概览。

---

## 核心约定速查

### 后端优先，接口先行
先写 Controller → Service → Mapper → Knife4j 可调试 → 再写前端

### 安全硬要求
- userId 从 JWT 解析，不从前端参数取
- 所有数据查询带 userId 过滤
- 密码 bcrypt 加密

### API 规范
- 统一前缀 `/api/v1/`，响应 `Result { code, message, data }`
- 分页 `PageResult { records, total, page, pageSize }`

### Git
- 格式：`<type>(<scope>): <subject>`
- 分支：`main`（稳定）← `dev`（开发）
- 一个 commit 只做一件事，不跨模块

### 数据库迁移
- 所有 DDL 变更必须通过 **Flyway** 脚本，禁止手动改库
- 脚本位置：`youshu-web/src/main/resources/db/migration/`
- 已提交的迁移脚本不可修改

### 测试
- 集成测试为主（Spring Boot Test + MockMvc + H2）
- 每个模块完成后补核心 API 测试

---

## 项目结构速查

```
youshu/
├── frontend/                # Vue 3 + Vite + Element Plus + Tailwind + ECharts
│   └── src/
│       ├── api/             # Axios 请求封装
│       ├── views/           # 页面组件
│       ├── components/      # 通用组件（layout/ai/common）
│       ├── stores/          # Pinia 状态
│       ├── router/          # 路由
│       ├── composables/     # 组合式函数
│       └── assets/          # 静态资源
├── backend/                 # Spring Boot 3.x + Maven 多模块 + MyBatis-Plus
│   ├── pom.xml              # 父 POM（依赖版本管理）
│   ├── youshu-common/       # 公共模块（Result、枚举、异常）
│   ├── youshu-security/     # 安全模块（JWT、鉴权 Filter）
│   ├── youshu-user/         # 用户领域
│   ├── youshu-course/       # 课程领域
│   ├── youshu-plan/         # 计划领域
│   ├── youshu-bill/         # 记账领域
│   ├── youshu-ai/           # AI 领域（Phase 2）
│   └── youshu-web/          # 启动模块 + 配置 + Flyway 脚本
│       └── src/main/resources/
│           ├── application.yml
│           ├── db/migration/ # Flyway SQL 脚本
│           └── prompts/      # AI Prompt 模板（Phase 2）
└── docs/                    # 所有项目文档
```
