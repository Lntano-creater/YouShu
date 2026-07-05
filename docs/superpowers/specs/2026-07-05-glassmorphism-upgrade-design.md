# 翠澜 2.0 — 模块化玻璃质感升级 设计规范

> 日期：2026-07-05 | 状态：已确认

---

## 目标

将课程表、计划看板、记账模块中的纯白/纯灰底色组件，统一升级为「模块专属毛玻璃 + 微渐变 + 发光边框」风格，深化翠澜设计系统，增加更丰富的视觉层次。

## 设计原则

### 三要素法则

每个组件升级包含三项改动：
1. **底色** — 毛玻璃渐变（`backdrop-filter: blur()` + 模块色微倾向）
2. **边框** — 微妙彩色边框替代纯灰边框
3. **悬浮** — 模块专属 glow shadow + 微上浮

### 模块色彩映射

| 模块 | 主色 | 卡片底色 | 发光色 | 分割线色 |
|------|------|---------|--------|---------|
| 课程表 | `#3D7A7C` | `rgba(240,249,247,0.82)` | `rgba(61,122,124,0.12)` | `rgba(61,122,124,0.06)` |
| 计划看板 | `#C89B6E` | `rgba(252,247,241,0.82)` | `rgba(200,155,110,0.12)` | `rgba(200,155,110,0.06)` |
| 记账 | `#5B82AF` | `rgba(241,246,252,0.82)` | `rgba(91,130,175,0.12)` | `rgba(91,130,175,0.06)` |

---

## 第一节：课程表模块

### 1.1 CourseCell（网格单元格）

| 属性 | 当前 | 目标 |
|------|------|------|
| 底色 | `var(--el-bg-color)` 纯白 | `linear-gradient(170deg, rgba(240,249,247,0.88), rgba(255,255,255,0.72))` + `backdrop-filter: blur(8px)` |
| 左边框 | 4px solid 课程色 | 保持不变 |
| 圆角 | 6px | 10px |
| 悬浮 | `box-shadow: 0 2px 8px rgba(0,0,0,0.1)` | 模块绿 glow shadow + `translateY(-1px)` |
| 内边距 | 6px 10px | 8px 12px |

### 1.2 CourseGridView（网格表格）

| 属性 | 当前 | 目标 |
|------|------|------|
| 表头底色 | 透明 | `rgba(61,122,124,0.04)` |
| 行分隔线 | `var(--el-border-color-light)` | `rgba(61,122,124,0.06)` |
| 时间列底色 | 无 | `rgba(61,122,124,0.02)` |
| 容器 | 无特殊样式 | 整体加卡片式 `border-radius: var(--radius-md)` |

### 1.3 CourseListView（列表表格）

- 覆写 `el-table` 表头底色为 `rgba(61,122,124,0.04)`
- stripe 色改为 `rgba(61,122,124,0.02)`
- 行悬浮色改为 `rgba(61,122,124,0.04)`

### 1.4 CourseEditDialog（编辑弹窗）

- el-dialog body 加微绿渐变底
- 颜色选择器圆点悬浮加 glow

---

## 第二节：计划看板模块

### 2.1 PlanCard（计划卡片）

| 属性 | 当前 | 目标 |
|------|------|------|
| 底色 | `bg-white` | `linear-gradient(170deg, rgba(252,247,241,0.88), rgba(255,255,255,0.72))` + `backdrop-filter: blur(10px)` |
| 边框 | 无 | `1px solid rgba(200,155,110,0.08)` |
| 悬浮 | `hover:shadow-md` 默认 | 铜色 glow shadow + `translateY(-2px)` |
| 超期态 | 红色左边框+默认底 | 红色左边框 + `rgba(192,57,43,0.03)` 暖底 |
| 完成态 | `bg-gray-50 opacity-70` | `opacity-60` + 铜色微底 |
| 展开分割线 | `border-gray-100` | `rgba(200,155,110,0.1)` |

### 2.2 KanbanColumn（看板列）

| 属性 | 当前 | 目标 |
|------|------|------|
| 底色 | `bg-gray-50` | 铜色毛玻璃渐变 + `backdrop-filter: blur(8px)` |
| 边框 | 无 | `1px solid rgba(200,155,110,0.06)` |
| DONE区分割线 | `border-gray-200` | `rgba(200,155,110,0.1)` |
| 徽章色 | 默认 info | 铜色调 |

### 2.3 ArchiveDrawer（归档抽屉）

- 归档卡片底色：`bg-gray-50` → 铜色毛玻璃底
- hover 加微铜色 glow

---

## 第三节：记账模块

### 3.1 BillStatsPanel（统计面板）

- 总支出数值：纯红 → `linear-gradient(135deg, #E74C3C, #C0392B)` 渐变红
- 图表卡标题栏底部加蓝宝石微分割线

### 3.2 BillListGroup（账单列表）

| 属性 | 当前 | 目标 |
|------|------|------|
| 日期分组头边框 | `border-gray-100` | `rgba(91,130,175,0.08)` |
| 行悬浮 | `hover:bg-blue-50` | `rgba(91,130,175,0.04)` + 微左移 |
| 金额色 | 纯 `text-red-500` | 保留红色但更柔和 |

### 3.3 BillFormDialog（记账弹窗）

- 金额输入框 focus 加蓝宝石 glow
- dialog body 加微蓝渐变底

### 3.4 QuickBillBar（快速记账）

- 模板按钮 hover 加蓝宝石 glow shadow

---

## 第四节：全局润色

### 4.1 Element Plus 全局覆盖增强

- `el-table` header：不同模块页面使用对应模块色微底
- `el-dialog` body：按模块加微色渐变
- `el-drawer` body：毛玻璃底色
- `el-input__wrapper` focus：加对应模块色 glow shadow

### 4.2 页面背景微调

- 各模块页面径向渐变透明度 0.05 → 0.07
- 添加极淡 CSS 点状纹理叠加层

### 4.3 字体微调

- 金额数字使用 `font-variant-numeric: tabular-nums` 等宽数字
- 标题字重微调为统一 `font-weight: 650`

---

## 实现策略

### 修改文件清单

| 优先级 | 文件 | 改动范围 |
|--------|------|---------|
| P0 | `style.css` | 全局 CSS 变量 + Element Plus 覆盖增强 + 新增模块工具类 |
| P0 | `PlanCard.vue` | 底色/边框/悬浮全部升级 |
| P0 | `KanbanColumn.vue` | 底色/边框升级 |
| P0 | `CourseCell.vue` | 底色/圆角/悬浮升级 |
| P0 | `CourseGridView.vue` | 表格底色/边框升级 |
| P1 | `BillListGroup.vue` | 悬浮色/分割线升级 |
| P1 | `BillStatsPanel.vue` | 数值渐变/分割线 |
| P1 | `CourseListView.vue` | el-table 覆盖 |
| P1 | `ArchiveDrawer.vue` | 卡片底色升级 |
| P2 | `CourseEditDialog.vue` | 微绿渐变底/颜色选择器 glow |
| P2 | `BillFormDialog.vue` | 微蓝渐变底/输入框 focus |
| P2 | `QuickBillBar.vue` | 按钮 hover glow |
| P2 | `PeriodSettingPanel.vue` | 微绿底 |
| P2 | `PlanEditDialog.vue` | 铜色微底 |
| P3 | 各页面 Vue | 背景渐变透明度微调 |

### 不变更项

- Dashboard.vue：设计已到位
- Login.vue / Register.vue：设计已到位
- Sidebar.vue / AppLayout.vue：设计已到位
- SakuraBg.vue：保持不变
