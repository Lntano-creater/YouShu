# 计划看板模块 — 详细设计

> 版本：v1.0 | 2026-07-05 | Phase 1.4

---

## 一、模块概述

计划看板模块允许用户创建、管理计划，按重要性分三列看板展示。计划可包含子任务列表，支持状态流转和归档。

**核心功能：**
- 计划 CRUD + 按重要性分列看板（🔴特别重要 / 🟡重要 / ⚪普通）
- 子任务 CRUD + 卡片内勾选
- 状态流转（待开始 → 进行中 → 完成）
- 手动归档 + 归档回看 + 取消归档
- 超期标红置顶 + 关联课程

---

## 二、后端设计

### 2.1 模块结构

```
youshu-plan/
├── pom.xml
└── src/main/java/com/youshu/plan/
    ├── entity/
    │   ├── Plan.java
    │   └── SubTask.java
    ├── mapper/
    │   ├── PlanMapper.java
    │   └── SubTaskMapper.java
    ├── model/dto/
    │   ├── PlanRequest.java
    │   ├── PlanVO.java
    │   ├── PlanStatusRequest.java
    │   └── SubTaskRequest.java
    ├── service/
    │   ├── PlanService.java
    │   └── SubTaskService.java
    ├── service/impl/
    │   ├── PlanServiceImpl.java
    │   └── SubTaskServiceImpl.java
    └── controller/
        └── PlanController.java
```

依赖关系：`youshu-plan` 依赖 `youshu-common` + `youshu-security` + `youshu-course`（关联课程查询）。

### 2.2 API 端点

| 方法 | 路径 | 说明 |
|------|------|------|
| `GET` | `/api/v1/plans` | 看板列表（不含已归档，按 importance + isOverdue + deadline 排序） |
| `POST` | `/api/v1/plans` | 创建计划（可含子任务列表） |
| `PUT` | `/api/v1/plans/{id}` | 更新计划 |
| `DELETE` | `/api/v1/plans/{id}` | 删除计划（级联删除子任务） |
| `PATCH` | `/api/v1/plans/{id}/status` | 状态流转（TODO / IN_PROGRESS / DONE，可任意方向） |
| `PATCH` | `/api/v1/plans/{id}/archive` | 归档单个计划（仅 DONE 状态可归档） |
| `PATCH` | `/api/v1/plans/archive-all` | 一键归档全部 DONE 计划 |
| `GET` | `/api/v1/plans/archived` | 已归档列表（分页） |
| `PATCH` | `/api/v1/plans/{id}/unarchive` | 取消归档（状态变为 TODO） |
| `POST` | `/api/v1/plans/{id}/subtasks` | 添加子任务 |
| `PATCH` | `/api/v1/subtasks/{id}/toggle` | 勾选/取消子任务 |
| `PUT` | `/api/v1/subtasks/{id}` | 更新子任务标题 |
| `DELETE` | `/api/v1/subtasks/{id}` | 删除子任务 |

### 2.3 DTO 设计

**PlanRequest：**
```java
{
  title: String (必填), description: String,
  deadline: LocalDateTime (必填),
  importance: "URGENT" | "IMPORTANT" | "NORMAL" (默认 NORMAL),
  status: "TODO" | "IN_PROGRESS" | "DONE" (默认 TODO),
  courseId: Long, relationType: "HOMEWORK" | "EXAM" | "PROJECT" | "OTHER",
  estimatedHours: Float,
  subtasks: [{ title: String }]
}
```

**PlanVO：**
```java
{
  id, title, description, deadline, importance, status,
  courseId, courseName,                   // 关联课程名称（查 CourseService 填充）
  relationType, estimatedHours,
  isOverdue: boolean,                     // deadline < now && status != DONE
  subtasks: [{ id, title, isCompleted, sortOrder }],
  completedAt, createdAt
}
```

### 2.4 业务规则

- **数据隔离**：所有操作从 JWT 取 userId，强制过滤；禁止前端传 userId
- **超期判断**：`deadline < now() && status != DONE` → `isOverdue = true`
- **状态流转**：任意方向，不做限制（TODO ↔ IN_PROGRESS ↔ DONE）
- **归档**：仅 DONE 状态可归档；取消归档后状态变为 TODO
- **级联删除**：删除计划时 `DELETE FROM sub_task WHERE plan_id = ?`
- **关联课程**：跨模块注入 CourseService，验证课程存在且属于当前用户，若课程被删除则 courseId 置 null
- **排序规则**：importance 优先级 → isOverdue → deadline ASC（同列内超期置顶，其余按截止日期升序）

---

## 三、前端设计

### 3.1 组件树

```
Plan.vue (页面)
├── 顶部工具栏 (新建按钮 + 归档入口 + 搜索)
├── KanbanBoard.vue (三列 grid 容器)
│   ├── KanbanColumn.vue (🔴特别重要)
│   │   ├── PlanCard.vue × N
│   │   │   ├── 标题 + deadline + 超期标红
│   │   │   ├── 进度条 (子任务完成数/总数)
│   │   │   ├── 展开区：子任务列表
│   │   │   │   ├── SubTaskItem.vue (checkbox + 标题 + 删除)
│   │   │   │   └── 内联输入框 (按回车添加)
│   │   │   └── 操作按钮 (状态切换/编辑/删除)
│   │   ├── DONE 折叠区（灰化，显示"全部归档"按钮）
│   │   └── 空状态引导
│   ├── KanbanColumn.vue (🟡重要)
│   └── KanbanColumn.vue (⚪普通)
├── PlanEditDialog.vue (创建/编辑弹窗)
└── ArchiveDrawer.vue (归档抽屉，右侧滑出)
```

### 3.2 关键交互

**PlanCard 状态：**
- **收起**：标题 + 截止日期 + 进度条（如 2/5）+ 状态下拉
- **展开**（点击卡片）：显示子任务列表 + 描述 + 关联课程 + 预计耗时
- **超期**：红色左边框 `border-l-4 border-red-500` + deadline 红色文字，列内自动置顶
- **DONE**：灰色背景折叠区，默认折叠，标题灰化 + 删除线

**PlanEditDialog：**
- 标题（必填）+ 截止日期（必填，DatePicker）+ 重要性（三按钮组，带颜色）
- 关联课程下拉（当前学期课程）+ 关联类型
- 预计耗时（数字输入）+ 描述（Textarea）
- 子任务编辑器：可添加/删除/编辑，不显示勾选状态（新建时都是未完成）
- 编辑模式复用同一弹窗，预填现有数据

**ArchiveDrawer：**
- ElDrawer 从右侧滑出
- 已归档计划列表（标题 + 完成时间 + "取消归档"按钮）
- 分页滚动加载

### 3.3 PlanStore

```js
// stores/plan.js
{
  state: {
    groupedPlans: { URGENT: [], IMPORTANT: [], NORMAL: [] },
    archivedPlans: [],
    loading: false,
  },
  actions: {
    fetchPlans(),           // GET /plans → 按 importance 分组
    createPlan(data),       // POST /plans
    updatePlan(id, data),   // PUT /plans/{id}
    deletePlan(id),         // DELETE /plans/{id}
    updateStatus(id, status),       // PATCH /plans/{id}/status
    archivePlan(id),                // PATCH /plans/{id}/archive
    archiveAllDone(importance),     // PATCH /plans/archive-all
    unarchivePlan(id),              // PATCH /plans/{id}/unarchive
    fetchArchived(params),          // GET /plans/archived
    addSubTask(planId, title),      // POST /plans/{id}/subtasks
    toggleSubTask(subtaskId),       // PATCH /subtasks/{id}/toggle
    removeSubTask(subtaskId),       // DELETE /subtasks/{id}
  }
}
```

### 3.4 视觉细节

- **三列布局**：`grid grid-cols-3 gap-4`，每列 `max-height: calc(100vh - 180px); overflow-y: auto`
- **列头**：🔴 红色 / 🟡 黄色 / ⚪ 灰色标识，加计划数量 badge
- **卡片**：白色背景 + 轻阴影，hover 上浮 2px + 阴影加深
- **DONE 区**：灰色背景 (#F0F0F0)，默认折叠，展开后显示完成计划
- **空状态**：每列无数据时显示引导文案，如"暂无特别重要任务 — 点击新建计划开始"

---

## 四、数据表

`plan` + `sub_task` 已在 Flyway V1 中创建，无需新增迁移脚本。

| 表 | 关键字段 | 索引 |
|----|---------|------|
| `plan` | id, user_id, title, deadline, importance, status, ... | `idx_plan_user_id`, `idx_plan_deadline`, `idx_plan_status` |
| `sub_task` | id, plan_id, title, is_completed, sort_order | `idx_sub_task_plan_id` |

---

## 五、与现有模块的关系

- `youshu-plan` 依赖 `youshu-course`：创建/更新计划时通过 `CourseService` 验证关联课程
- PlanVO 中 `courseName` 通过跨模块调用 `CourseService.getById(courseId)` 填充
- Dashboard 今日课程+紧急计划卡片在 Phase 1.6 实现，届时调用 PlanService 获取数据

---

## 六、安全约束

- userId 从 JWT 解析，不从前端接收
- 所有 Mapper 查询带 userId 过滤
- 子任务操作需验证其所属 plan 的 userId
- 跨模块调用 CourseService 需验证课程属于当前用户
