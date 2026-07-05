# 翠澜 2.0 玻璃质感升级 实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将课程表、计划看板、记账模块中的纯白/纯灰底色组件统一升级为模块专属毛玻璃 + 微渐变 + 发光边框风格。

**Architecture:** 纯 CSS 升级，零逻辑变更。在 `style.css` 注入全局 CSS 变量和 Element Plus 深度覆盖，各组件 scoped style 中使用新的 CSS 变量替换旧的 Tailwind 纯色类。每个模块使用其专属色调（课程=翡翠绿、计划=铜色、记账=蓝宝石）。

**Tech Stack:** Vue 3 scoped CSS + CSS 变量 + Tailwind CSS + Element Plus 深度覆盖

## 全局约束

- 不修改任何 `<script>` 或 `<template>` 逻辑
- 各模块组件使用对应模块 CSS 变量（课程=jade、计划=copper、记账=sapphire）
- 所有毛玻璃效果使用 `backdrop-filter: blur()` + `-webkit-backdrop-filter: blur()`
- 悬浮效果统一使用 `transition: all 0.3s ease`
- 圆角统一为 `var(--radius-sm)` (8px) 或 `var(--radius-md)` (14px)

---

### Task 1: 全局 CSS — 新增变量 + Element Plus 深度覆盖 + 工具类

**Files:**
- Modify: `frontend/src/style.css`

**Interfaces:**
- Produces: 新 CSS 变量（模块分割线色、悬浮底色、模块 glow shadow）、`.glass-card-{module}` 工具类、el-table/el-drawer/el-dialog 全局深度覆盖

- [ ] **Step 1: 在 `:root` 中新增 CSS 变量**

在 `--shadow-glow-bill` 之后、`--radius-sm` 之前插入：

```css
  /* ---- module divider colors ---- */
  --divider-course: rgba(61, 122, 124, 0.06);
  --divider-plan:   rgba(200, 155, 110, 0.06);
  --divider-bill:   rgba(91, 130, 175, 0.06);

  /* ---- module hover backgrounds ---- */
  --hover-course: rgba(61, 122, 124, 0.04);
  --hover-plan:   rgba(200, 155, 110, 0.04);
  --hover-bill:   rgba(91, 130, 175, 0.04);

  /* ---- module stripe backgrounds ---- */
  --stripe-course: rgba(61, 122, 124, 0.02);
  --stripe-plan:   rgba(200, 155, 110, 0.02);
  --stripe-bill:   rgba(91, 130, 175, 0.02);

  /* ---- module header backgrounds ---- */
  --header-course: rgba(61, 122, 124, 0.05);
  --header-plan:   rgba(200, 155, 110, 0.05);
  --header-bill:   rgba(91, 130, 175, 0.05);

  /* ---- module card glass backgrounds ---- */
  --glass-course: linear-gradient(170deg, rgba(240,249,247,0.88) 0%, rgba(255,255,255,0.72) 100%);
  --glass-plan:   linear-gradient(170deg, rgba(252,247,241,0.88) 0%, rgba(255,255,255,0.72) 100%);
  --glass-bill:   linear-gradient(170deg, rgba(241,246,252,0.88) 0%, rgba(255,255,255,0.72) 100%);
```

- [ ] **Step 2: 新增全局毛玻璃工具类**

在 `/* ---- reduced motion ---- */` 之前插入：

```css
/* ---- module glass utility classes ---- */
.glass-card-course {
  background: var(--glass-course);
  backdrop-filter: blur(10px); -webkit-backdrop-filter: blur(10px);
  border: 1px solid var(--divider-course);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-md);
  transition: all 0.35s ease;
}
.glass-card-course:hover {
  box-shadow: var(--shadow-glow-course);
  transform: translateY(-2px);
}

.glass-card-plan {
  background: var(--glass-plan);
  backdrop-filter: blur(10px); -webkit-backdrop-filter: blur(10px);
  border: 1px solid var(--divider-plan);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-md);
  transition: all 0.35s ease;
}
.glass-card-plan:hover {
  box-shadow: var(--shadow-glow-plan);
  transform: translateY(-2px);
}

.glass-card-bill {
  background: var(--glass-bill);
  backdrop-filter: blur(10px); -webkit-backdrop-filter: blur(10px);
  border: 1px solid var(--divider-bill);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-md);
  transition: all 0.35s ease;
}
.glass-card-bill:hover {
  box-shadow: var(--shadow-glow-bill);
  transform: translateY(-2px);
}

/* ---- dot pattern texture overlay ---- */
.bg-dot-texture {
  background-image: radial-gradient(circle, rgba(0,0,0,0.03) 1px, transparent 1px);
  background-size: 20px 20px;
}
```

- [ ] **Step 3: 新增 Element Plus el-table 全局覆盖**

在 el-input 覆盖之后插入：

```css
/* ---- el-table module overrides ---- */
.el-table {
  --el-table-bg-color: transparent;
  --el-table-tr-bg-color: transparent;
  --el-table-header-bg-color: transparent;
  border-radius: var(--radius-md);
  overflow: hidden;
}
.el-table th.el-table__cell {
  background: var(--header-course) !important;
  border-bottom: 2px solid var(--divider-course) !important;
  font-weight: 600;
  color: var(--text-primary);
}
.el-table--striped .el-table__body tr.el-table__row--striped td.el-table__cell {
  background: var(--stripe-course) !important;
}
.el-table__body tr:hover > td.el-table__cell {
  background: var(--hover-course) !important;
}
.el-table__body tr.el-table__row {
  transition: background 0.25s ease;
}
.el-table td.el-table__cell {
  border-bottom: 1px solid var(--divider-course);
}
```

- [ ] **Step 4: 新增 el-drawer / el-dialog 全局微底覆盖**

```css
/* ---- el-drawer / el-dialog glass body ---- */
.el-drawer__body {
  background: linear-gradient(180deg, rgba(255,255,255,0.3) 0%, rgba(255,255,255,0.5) 100%);
}
.el-dialog__body {
  background: linear-gradient(180deg, rgba(255,255,255,0.35) 0%, rgba(255,255,255,0.55) 100%);
  border-radius: 0 0 var(--radius-lg) var(--radius-lg);
}

/* ---- el-input focus glow ---- */
.el-input.is-focus .el-input__wrapper {
  box-shadow: 0 0 0 1px var(--jade-mid) inset !important;
}
.el-textarea.is-focus .el-textarea__inner {
  box-shadow: 0 0 0 1px var(--jade-mid) inset !important;
}
```

- [ ] **Step 5: 验证** — 运行 `cd frontend && npm run dev`，确认全局样式无破坏、CSS 变量可正常引用

- [ ] **Step 6: Commit**

```bash
git add frontend/src/style.css
git commit -m "feat(style): add glassmorphism CSS variables, utility classes, and Element Plus overrides"
```

---

### Task 2: 计划看板 — PlanCard + KanbanColumn 升级

**Files:**
- Modify: `frontend/src/components/plan/PlanCard.vue`
- Modify: `frontend/src/components/plan/KanbanColumn.vue`

**Interfaces:**
- Consumes: `--glass-plan`, `--shadow-glow-plan`, `--divider-plan`, `--hover-plan` CSS 变量（Task 1）

- [ ] **Step 1: 替换 PlanCard 模板中的 Tailwind 类**

将第 72-75 行的 `:class` 绑定替换为：

```html
  <div
    :class="[
      'plan-card',
      { 'border-l-4 border-red-500': plan.isOverdue },
      { 'is-done': isDone() },
    ]"
    @click="toggleExpand"
  >
```

将第 104 行展开分割线 `border-t border-gray-100` 替换为：
```html
    <div v-if="expanded" class="plan-expand" @click.stop>
```

- [ ] **Step 2: 重写 PlanCard scoped style**

将整个 `<style scoped>` 块替换为：

```css
<style scoped>
.plan-card {
  margin-bottom: 8px;
  background: var(--glass-plan);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  border: 1px solid var(--divider-plan);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-sm);
  padding: 12px;
  cursor: pointer;
  transition: all 0.35s ease;
}
.plan-card:hover {
  box-shadow: var(--shadow-glow-plan);
  transform: translateY(-2px);
}
.plan-card.is-done {
  opacity: 0.55;
  background: linear-gradient(170deg, rgba(245,242,238,0.7) 0%, rgba(255,255,255,0.55) 100%);
}
.plan-card.is-done:hover {
  box-shadow: var(--shadow-md);
  transform: translateY(-1px);
}

.plan-expand {
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid var(--divider-plan);
}
</style>
```

- [ ] **Step 3: 替换 KanbanColumn 模板中的 `bg-gray-50`**

将第 27 行 `class="kanban-column flex flex-col bg-gray-50 rounded-lg p-3"` 替换为：

```html
  <div class="kanban-column flex flex-col rounded-lg p-3">
```

将第 59 行 DONE 区分割线 `border-t border-gray-200` 替换为：
```html
    <div v-if="donePlans(plans).length > 0" class="done-section">
```

将第 62 行 `text-xs text-gray-400` 替换为：
```html
        <span class="done-label">已完成 · {{ donePlans(plans).length }}</span>
```

- [ ] **Step 4: 重写 KanbanColumn scoped style**

将整个 `<style scoped>` 块替换为：

```css
<style scoped>
.kanban-column {
  max-height: calc(100vh - 180px);
  background: linear-gradient(175deg, rgba(252,247,241,0.78) 0%, rgba(255,255,255,0.6) 100%);
  backdrop-filter: blur(8px);
  -webkit-backdrop-filter: blur(8px);
  border: 1px solid var(--divider-plan);
  box-shadow: var(--shadow-sm);
}

.done-section {
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid var(--divider-plan);
}

.done-label {
  font-size: 0.75rem;
  color: var(--text-muted);
}
</style>
```

- [ ] **Step 5: 验证** — `npm run dev`，检查计划看板卡片和列背景是否为铜色毛玻璃、悬浮 glow 效果

- [ ] **Step 6: Commit**

```bash
git add frontend/src/components/plan/PlanCard.vue frontend/src/components/plan/KanbanColumn.vue
git commit -m "feat(plan): upgrade PlanCard and KanbanColumn to frosted glass with copper module tones"
```

---

### Task 3: 课程表 — CourseCell + CourseGridView 升级

**Files:**
- Modify: `frontend/src/components/course/CourseCell.vue`
- Modify: `frontend/src/components/course/CourseGridView.vue`

**Interfaces:**
- Consumes: `--glass-course`, `--shadow-glow-course`, `--divider-course`, `--header-course`, `--stripe-course` CSS 变量（Task 1）

- [ ] **Step 1: 重写 CourseCell scoped style**

将 `CourseCell.vue` 的 `<style scoped>` 块替换为：

```css
<style scoped>
.course-cell {
  background: var(--glass-course);
  backdrop-filter: blur(8px);
  -webkit-backdrop-filter: blur(8px);
  border-left: 4px solid #4A90D9;
  border-radius: 10px;
  padding: 8px 12px;
  margin: 2px 0;
  cursor: pointer;
  transition: all 0.3s ease;
  font-size: 13px;
  min-height: 56px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  border: 1px solid var(--divider-course);
  border-left-width: 4px;
}
.course-cell:hover {
  box-shadow: var(--shadow-glow-course);
  transform: translateY(-1px);
}
.course-cell.out-of-range { opacity: 0.35; }
.course-name { font-weight: 600; color: var(--text-primary); }
.course-info { font-size: 11px; color: var(--text-secondary); margin-top: 2px; }
.course-weeks { font-size: 10px; color: var(--text-muted); margin-top: 2px; }
.week-type-tag {
  background: rgba(61,122,124,0.08);
  padding: 0 4px; border-radius: 3px; margin-left: 4px;
}
</style>
```

- [ ] **Step 2: 重写 CourseGridView scoped style**

将 `CourseGridView.vue` 的 `<style scoped>` 块替换为：

```css
<style scoped>
.grid-view { overflow-x: auto; }
.grid-table { min-width: 900px; border-radius: var(--radius-md); overflow: hidden; }

.grid-header {
  display: grid;
  grid-template-columns: 80px repeat(7, 1fr);
  border-bottom: 2px solid var(--divider-course);
  background: var(--header-course);
}
.time-col-header, .day-col-header {
  padding: 12px 4px; text-align: center; font-weight: 600; font-size: 14px;
  color: var(--text-secondary);
}

.grid-row {
  display: grid;
  grid-template-columns: 80px repeat(7, 1fr);
  border-bottom: 1px solid var(--divider-course);
  min-height: 64px;
  transition: background 0.2s ease;
}
.grid-row:hover { background: var(--stripe-course); }

.time-cell {
  padding: 4px; text-align: center;
  border-right: 1px solid var(--divider-course);
  background: var(--stripe-course);
  display: flex; flex-direction: column; justify-content: center; align-items: center;
}
.period-num { font-weight: 600; font-size: 13px; color: var(--text-primary); }
.period-time { font-size: 10px; color: var(--text-muted); }

.day-cell {
  padding: 2px; position: relative;
  border-right: 1px solid var(--divider-course);
}
.cell-wrapper { width: 100%; }
</style>
```

- [ ] **Step 3: 验证** — 检查课程网格视图的毛玻璃单元格、表头淡绿底、时间列淡绿底

- [ ] **Step 4: Commit**

```bash
git add frontend/src/components/course/CourseCell.vue frontend/src/components/course/CourseGridView.vue
git commit -m "feat(course): upgrade CourseCell and CourseGridView to jade frosted glass"
```

---

### Task 4: 课程表 — CourseListView + CourseEditDialog + PeriodSettingPanel 升级

**Files:**
- Modify: `frontend/src/components/course/CourseListView.vue`
- Modify: `frontend/src/components/course/CourseEditDialog.vue`
- Modify: `frontend/src/components/course/PeriodSettingPanel.vue`

**Interfaces:**
- Consumes: `--divider-course`, `--hover-course`, `--header-course`, `--stripe-course` CSS 变量（Task 1）

- [ ] **Step 1: CourseListView — 新增 scoped el-table 覆盖**

在 `CourseListView.vue` 的 `<style scoped>` 块末尾追加：

```css
/* el-table 模块色覆盖 */
:deep(.el-table th.el-table__cell) {
  background: var(--header-course) !important;
  border-bottom: 2px solid var(--divider-course) !important;
}
:deep(.el-table--striped .el-table__body tr.el-table__row--striped td.el-table__cell) {
  background: var(--stripe-course) !important;
}
:deep(.el-table__body tr:hover > td.el-table__cell) {
  background: var(--hover-course) !important;
}
:deep(.el-table td.el-table__cell) {
  border-bottom: 1px solid var(--divider-course);
}
.list-toolbar {
  display: flex; gap: 12px; margin-bottom: 16px;
  padding-bottom: 14px;
  border-bottom: 1px solid var(--divider-course);
}
```

- [ ] **Step 2: CourseEditDialog — 颜色选择器 glow**

在 `CourseEditDialog.vue` 的 `<style scoped>` 块中，将 `.color-dot.active` 的 `box-shadow` 替换为：

```css
.color-dot.active {
  border-color: #fff;
  box-shadow: 0 0 0 3px var(--jade-mid), 0 0 12px rgba(61,122,124,0.25), 0 2px 8px rgba(0,0,0,0.12);
}
```

并新增：
```css
.color-dot:hover {
  transform: scale(1.18);
  box-shadow: 0 0 0 2px var(--jade-light), 0 2px 8px rgba(61,122,124,0.15);
}
```

- [ ] **Step 3: PeriodSettingPanel — 节次行玻璃底**

在 `PeriodSettingPanel.vue` 的 `<style scoped>` 块中新增：

```css
.period-list { display: flex; flex-direction: column; gap: 8px; }
.period-row {
  display: flex; align-items: center; gap: 6px;
  padding: 8px 10px;
  background: var(--glass-course);
  backdrop-filter: blur(6px);
  -webkit-backdrop-filter: blur(6px);
  border: 1px solid var(--divider-course);
  border-radius: var(--radius-sm);
  transition: all 0.2s ease;
}
.period-row:hover {
  box-shadow: var(--shadow-glow-course);
}
```

- [ ] **Step 4: 验证** — 检查列表视图表格行色、颜色选择器 glow、节次设置面板玻璃底

- [ ] **Step 5: Commit**

```bash
git add frontend/src/components/course/CourseListView.vue frontend/src/components/course/CourseEditDialog.vue frontend/src/components/course/PeriodSettingPanel.vue
git commit -m "feat(course): upgrade CourseListView, CourseEditDialog, PeriodSettingPanel with jade module tones"
```

---

### Task 5: 记账 — BillListGroup + BillStatsPanel + BillFormDialog + QuickBillBar 升级

**Files:**
- Modify: `frontend/src/components/bill/BillListGroup.vue`
- Modify: `frontend/src/components/bill/BillStatsPanel.vue`
- Modify: `frontend/src/components/bill/BillFormDialog.vue`
- Modify: `frontend/src/components/bill/QuickBillBar.vue`

**Interfaces:**
- Consumes: `--divider-bill`, `--hover-bill`, `--shadow-glow-bill` CSS 变量（Task 1）

- [ ] **Step 1: BillListGroup — 替换日期分组头样式**

将模板第 43 行日期分组头 `border-b border-gray-100` 替换为：

```html
        <div class="date-group-header">
          <span class="date-label">📅 {{ dayLabel(date) }}</span>
          <span class="date-total">¥{{ dayTotal(bills) }}</span>
        </div>
```

将第 50 行账单行 `hover:bg-blue-50` 替换为：
```html
          class="bill-item"
```

在 `<style scoped>` 中新增（保留现有 scoped 内容）：

```css
.date-group { margin-bottom: 16px; }
.date-group-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 8px 4px;
  border-bottom: 1px solid var(--divider-bill);
}
.date-label { font-size: 0.875rem; font-weight: 600; color: var(--text-primary); }
.date-total { font-size: 0.875rem; color: var(--sapphire); font-family: 'SF Mono', 'Cascadia Code', 'Consolas', monospace; }

.bill-item {
  display: flex; align-items: center; justify-content: space-between;
  padding: 12px 4px;
  border-radius: var(--radius-sm);
  transition: all 0.25s ease;
}
.bill-item:hover {
  background: var(--hover-bill);
  transform: translateX(2px);
}
```

- [ ] **Step 2: BillStatsPanel — 总支出数值改为渐变**

将模板第 23 行数值 `text-3xl font-bold text-red-500` 替换为：

```html
        <p class="expense-amount">
          ¥{{ store.stats?.totalExpense?.toFixed(2) || '0.00' }}
        </p>
```

在 `<style scoped>` 中新增：

```css
.stat-card {
  min-height: 240px;
}
.expense-amount {
  font-size: 1.875rem; line-height: 2.25rem; font-weight: 800;
  background: linear-gradient(135deg, #E74C3C, #C0392B);
  -webkit-background-clip: text; -webkit-text-fill-color: transparent;
  background-clip: text;
  font-variant-numeric: tabular-nums;
}
:deep(.el-card__header) {
  border-bottom: 1px solid var(--divider-bill) !important;
}
```

- [ ] **Step 3: BillFormDialog — 无额外样式变更（el-dialog 全局已覆盖）**

无修改 — el-dialog 的全局毛玻璃覆盖已在 Task 1 中完成。

- [ ] **Step 4: QuickBillBar — 按钮 hover glow**

在 `QuickBillBar.vue` 的 `<style scoped>` 块中新增：

```css
.quick-bill-bar {
  overflow-x: auto; white-space: nowrap; scrollbar-width: thin;
}
:deep(.el-button--primary.is-plain) {
  border-color: var(--sapphire-light);
  color: var(--sapphire);
}
:deep(.el-button--primary.is-plain:hover) {
  box-shadow: var(--shadow-glow-bill);
  border-color: var(--sapphire);
}
```

- [ ] **Step 5: 验证** — 检查账单列表行悬浮、统计数值渐变、快速记账按钮 glow

- [ ] **Step 6: Commit**

```bash
git add frontend/src/components/bill/BillListGroup.vue frontend/src/components/bill/BillStatsPanel.vue frontend/src/components/bill/QuickBillBar.vue
git commit -m "feat(bill): upgrade BillListGroup, BillStatsPanel, QuickBillBar with sapphire module tones"
```

---

### Task 6: 计划模块收尾 — ArchiveDrawer + PlanEditDialog 升级

**Files:**
- Modify: `frontend/src/components/plan/ArchiveDrawer.vue`
- Modify: `frontend/src/components/plan/PlanEditDialog.vue`

**Interfaces:**
- Consumes: `--glass-plan`, `--divider-plan`, `--shadow-glow-plan` CSS 变量（Task 1）

- [ ] **Step 1: ArchiveDrawer — 归档卡片底色替换**

将模板第 45 行 `bg-gray-50 rounded-lg` 替换为：

```html
      <div v-for="plan in planStore.archivedPlans" :key="plan.id" class="archive-card">
```

在 `<style scoped>` 中新增：

```css
.archive-card {
  background: var(--glass-plan);
  backdrop-filter: blur(8px);
  -webkit-backdrop-filter: blur(8px);
  border: 1px solid var(--divider-plan);
  border-radius: var(--radius-md);
  padding: 12px;
  margin-bottom: 10px;
  transition: all 0.3s ease;
}
.archive-card:hover {
  box-shadow: var(--shadow-glow-plan);
  transform: translateY(-1px);
}
```

- [ ] **Step 2: PlanEditDialog — 无额外变更（el-dialog 全局已覆盖）**

- [ ] **Step 3: 验证** — 检查归档抽屉卡片背景和悬浮效果

- [ ] **Step 4: Commit**

```bash
git add frontend/src/components/plan/ArchiveDrawer.vue
git commit -m "feat(plan): upgrade ArchiveDrawer cards to copper frosted glass"
```

---

### Task 7: 页面背景微调 — Course / Plan / Bill 页面

**Files:**
- Modify: `frontend/src/views/Course.vue`
- Modify: `frontend/src/views/Plan.vue`
- Modify: `frontend/src/views/Bill.vue`

**Interfaces:**
- Consumes: None new

- [ ] **Step 1: Course.vue — 背景渐变透明度 0.05 → 0.07**

将 `.course-page` 中的 `rgba(61,122,124,0.05)` 改为 `rgba(61,122,124,0.07)`：

```css
.course-page {
  padding: 8px 0;
  position: relative;
  min-height: calc(100vh - 140px);
  background: radial-gradient(ellipse at 70% 0%, rgba(61,122,124,0.07) 0%, transparent 55%);
  border-radius: var(--radius-lg);
}
```

- [ ] **Step 2: Plan.vue — 背景渐变透明度 0.05 → 0.07**

将 `.plan-page` 中的 `rgba(200,155,110,0.05)` 改为 `rgba(200,155,110,0.07)`：

```css
.plan-page {
  min-height: calc(100vh - 120px);
  background: radial-gradient(ellipse at 50% 0%, rgba(200,155,110,0.07) 0%, transparent 55%);
  border-radius: var(--radius-lg);
  padding: 8px 0;
}
```

- [ ] **Step 3: Bill.vue — 背景渐变透明度 0.05 → 0.07**

将 `.bill-page` 中的 `rgba(91,130,175,0.05)` 改为 `rgba(91,130,175,0.07)`：

```css
.bill-page {
  max-width: 1200px;
  min-height: calc(100vh - 140px);
  background: radial-gradient(ellipse at 60% 0%, rgba(91,130,175,0.07) 0%, transparent 55%);
  border-radius: var(--radius-lg);
  padding: 8px 0;
}
```

- [ ] **Step 4: 验证** — 检查三个模块页面背景渐变是否更明显但不过分

- [ ] **Step 5: Commit**

```bash
git add frontend/src/views/Course.vue frontend/src/views/Plan.vue frontend/src/views/Bill.vue
git commit -m "feat(views): increase page background gradient opacity for stronger module ambiance"
```

---

### 最终验证

全部 7 个 Task 完成后，运行：

```bash
cd frontend && npm run dev
```

逐页检查：
- `/dashboard` — 三张卡片保持原有设计
- `/course` — 网格单元格毛玻璃、列表表格翠绿覆盖、弹窗微绿底
- `/plan` — 卡片/列毛玻璃铜色底、悬浮 glow、归档铜色卡片
- `/bill` — 统计数值渐变、列表行蓝宝石悬浮、按钮 glow
- `/login` — 保持不变
- `/register` — 保持不变
