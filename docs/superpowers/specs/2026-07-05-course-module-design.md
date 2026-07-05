# 课程表模块 — 详细设计文档

> 版本：v1.0 | 日期：2026-07-05 | 状态：待审查

---

## 一、设计目标

实现有数 (YouShu) Phase 1.3 课程表模块，让用户能够添加课程并在 7 天网格视图中查看，支持学期隔离、单双周、节次自定义。

---

## 二、后端设计

### 2.1 模块结构

```
youshu-course/
└── src/main/java/com/youshu/course/
    ├── controller/
    │   ├── CourseController.java          # 课程 CRUD + 批量删除 + 今日课程
    │   └── PeriodSettingController.java   # 节次设置懒初始化 + 更新 + 重置
    ├── service/
    │   ├── CourseService.java
    │   └── PeriodSettingService.java
    ├── service/impl/
    │   ├── CourseServiceImpl.java
    │   └── PeriodSettingServiceImpl.java
    ├── mapper/
    │   ├── CourseMapper.java
    │   └── PeriodSettingMapper.java
    ├── entity/
    │   ├── Course.java
    │   └── PeriodSetting.java
    └── model/dto/
        ├── CourseRequest.java         # 新增/编辑课程请求体
        ├── CourseVO.java              # 课程返回视图
        ├── PeriodSettingDTO.java      # 单条节次
        ├── PeriodSettingBatchUpdateRequest.java  # 批量更新节次
        └── BatchDeleteRequest.java    # 批量删除请求
```

### 2.2 API 设计

**Base URL:** `/api/v1`

#### 2.2.1 课程接口

| 方法 | 路径 | 说明 | 鉴权 |
|------|------|------|------|
| `GET` | `/courses` | 分页查询当前用户课程，参数：`semester`（必填）、`keyword`（可选）、`page`、`pageSize` | ✅ |
| `GET` | `/courses/{id}` | 单条课程详情 | ✅ |
| `POST` | `/courses` | 新增课程 | ✅ |
| `PUT` | `/courses/{id}` | 更新课程 | ✅ |
| `DELETE` | `/courses/{id}` | 删除课程 | ✅ |
| `DELETE` | `/courses/batch` | 批量删除（body: `{ids: [1,2,3]}`） | ✅ |
| `GET` | `/courses/today` | 获取今日课程列表（给 Dashboard 使用） | ✅ |

**冲突检测：** 新增/编辑课程时，后端检查同用户、同学期、同一 `day_of_week`、重叠节次、重叠周数范围的已有课程。如有冲突，返回 HTTP 200 但 `data.conflicts` 字段携带冲突课程列表，前端据此弹出确认提示。允许用户强制保存。

**课程颜色：** 新增时若不传 `color`，默认使用项目主色调 `#4A90D9`。

#### 2.2.2 节次设置接口

| 方法 | 路径 | 说明 | 鉴权 |
|------|------|------|------|
| `GET` | `/period-settings?semester=xxx` | 获取学期节次列表；不存在时自动懒初始化默认 12 节模板并返回 | ✅ |
| `PUT` | `/period-settings` | 批量更新节次（替换式：删除旧数据，写入新数据） | ✅ |
| `POST` | `/period-settings/reset?semester=xxx` | 恢复默认 12 节模板（先删后建） | ✅ |

#### 2.2.3 默认节次模板（12 节）

| 节次 | 开始时间 | 结束时间 | 标签 |
|------|---------|---------|------|
| 1 | 08:00 | 08:45 | 第1节 |
| 2 | 08:55 | 09:40 | 第2节 |
| 3 | 10:00 | 10:45 | 第3节 |
| 4 | 10:55 | 11:40 | 第4节 |
| 5 | 14:00 | 14:45 | 第5节 |
| 6 | 14:55 | 15:40 | 第6节 |
| 7 | 16:00 | 16:45 | 第7节 |
| 8 | 16:55 | 17:40 | 第8节 |
| 9 | 19:00 | 19:45 | 第9节 |
| 10 | 19:55 | 20:40 | 第10节 |
| 11 | 20:50 | 21:35 | 第11节 |
| 12 | 21:45 | 22:30 | 第12节 |

### 2.3 学期自动计算逻辑

```java
// 伪代码
public static String getCurrentSemester() {
    int year = LocalDate.now().getYear();
    int month = LocalDate.now().getMonthValue();
    if (month >= 8) {          // 8月-1月 → 第一学期
        return year + "-" + (year + 1) + "-1";
    } else {                   // 2月-7月 → 第二学期
        return (year - 1) + "-" + year + "-2";
    }
}
```

暑假（7-8月）期间，默认显示刚结束的第二学期。

### 2.4 数据安全

- userId 从 JWT `UserContext` 解析，不从前端参数取
- Service 层所有查询强制带 `userId` 过滤
- 批量删除前校验所有 `ids` 属于当前用户
- 课程详情/更新/删除前校验归属

### 2.5 数据库

- 表已存在于 `V1__init_schema.sql`：`course`、`period_setting`
- `day_of_week` 字段为 MySQL JSON 类型，存储 `[1,3,5]` 格式
- MyBatis-Plus 使用 `JacksonTypeHandler` 或自定义 `JsonListTypeHandler` 处理 JSON ↔ `List<Integer>` 映射
- `color` 字段为 VARCHAR(7)，存储 hex 色值如 `#4A90D9`

---

## 三、前端设计

### 3.1 组件树

```
Course.vue （主页面 — 状态管理）
├── 顶部工具栏
│   ├── 学期下拉选择器（ElSelect，标记"当前学期"）
│   ├── Tab 切换：ElTabs「网格视图」「列表视图」
│   ├── 周数选择器（← ElButton | 第 5 周 | ElButton →）
│   ├── 单双周图例 — 小标签「单周 ● / 双周 ○」
│   ├── ElButton「添加课程」（primary）
│   └── ElButton「节次设置」
│
├── CourseGridView.vue（网格视图）
│   ├── 表头行：星期一到星期日 7 列
│   ├── 时间列（固定左侧）：显示节次时间
│   └── 课程卡片 CourseCell.vue
│       ├── 按节次范围合并单元格（rowspan）
│       ├── 显示：课程名 + 教师 + 地点
│       ├── 颜色左侧边框条（4px 宽）
│       ├── 底部小字：第 N-M 周，单/双周
│       ├── 超出当前周范围 → 半透明（opacity: 0.4）
│       ├── 同时间段冲突 → 并排显示（各占 50% 宽度）
│       └── 点击 → 打开 CourseEditDialog
│
├── CourseListView.vue（列表视图）
│   ├── ElTable
│   │   ├── 列：名称 / 教师 / 周几 / 节次 / 周数范围 / 单双周 / 类型 / 操作
│   │   ├── 多选列（type="selection"）+ 批量删除按钮
│   │   └── 点击课程名 → 跳转网格视图并高亮定位
│   └── 搜索框 + 学期筛选
│
├── CourseEditDialog.vue（新增/编辑弹窗）
│   ├── 课程名称（ElInput，必填，max 100）
│   ├── 教师（ElInput，选填）
│   ├── 地点（ElInput，选填）
│   ├── 上课周几（ElCheckboxGroup，多选：1=周一 ~ 7=周日）
│   ├── 起始节次 / 结束节次（ElInputNumber，1~12）
│   ├── 起始周 / 结束周（ElInputNumber，1~20）
│   ├── 单双周（ElRadioGroup：每周 ALL / 单周 ODD / 双周 EVEN）
│   ├── 颜色标签（10 色圆点，点击选中高亮边框）
│   ├── 课程类型（ElSelect：必修/选修/公选）
│   ├── 备注（ElInput type="textarea"，max 200）
│   ├── 学期（自动填充，只读显示）
│   ├── 冲突提示条（v-if conflicts.length > 0，黄色警告）
│   └── 底部按钮：取消 / 保存 / 删除（编辑模式）
│
└── PeriodSettingPanel.vue（抽屉 Drawer）
    ├── 节次列表：每行 [序号] [开始时间 ElTimePicker] [结束时间 ElTimePicker] [标签]
    ├── 添加节次 / 删除节次 按钮
    └── 恢复默认模板按钮（二次确认弹窗）
```

### 3.2 10 色预设色盘

| 颜色名 | Hex | 色块样式 |
|--------|-----|---------|
| 默认蓝 | `#4A90D9` | 项目主色调 |
| 清新绿 | `#5CB85C` | 绿色 |
| 暖橙色 | `#F0AD4E` | 橙色 |
| 优雅紫 | `#9B59B6` | 紫色 |
| 柔和粉 | `#E91E63` | 粉色 |
| 天空蓝 | `#5BC0DE` | 青色 |
| 岩石灰 | `#7F8C8D` | 灰色 |
| 珊瑚红 | `#E74C3C` | 红色 |
| 茶棕色 | `#8D6E63` | 棕色 |
| 靛蓝色 | `#3F51B5` | 深蓝 |

色盘组件：一排圆点色块（24px 直径），点击选中时显示 2px 白色边框 + 外阴影。默认选中第一个（默认蓝 `#4A90D9`）。

### 3.3 课程卡片合并逻辑（网格视图）

1. 获取当前学期所有课程数据
2. 按 `day_of_week` → 列，按 `period_start` / `period_end` → 行
3. 每门课在对应列中从 period_start 行到 period_end 行合并为一个卡片
4. 同一时隙有两门课 → 各占 50% 宽度并排
5. 根据当前选中周数 + 课程的 `week_type` 判断显示或隐藏：
   - `ALL` → 始终显示
   - `ODD` + 当前周为奇数 → 显示
   - `EVEN` + 当前周为偶数 → 显示
   - 其他组合 → 隐藏
6. 当前周超出课程的 `week_start` ~ `week_end` 范围 → 半透明
7. CSS Grid 或 Table 布局实现

### 3.4 空状态

- **无课程时**：网格区域显示空状态插画 + 文案"还没有课程，点击添加第一门课 →"，箭头指向"添加课程"按钮
- **无节次设置时**（几乎不会出现，因为懒初始化）：提示配置节次
- **某列无课程**：该列显示为空白网格（保留节次行）

### 3.5 状态管理

使用 Pinia `useCourseStore`：
- `currentSemester` — 当前选中的学期
- `currentWeek` — 当前选中的周数
- `courses[]` — 当前学期课程列表
- `periodSettings[]` — 当前学期节次设置
- `activeView` — 'grid' | 'list'
- 方法：`fetchCourses()`, `fetchPeriodSettings()`, `addCourse()`, `updateCourse()`, `deleteCourse()`, `setWeek()`, `setSemester()`

### 3.6 前端路由

已存在于 `frontend/src/router/index.js`：
```js
{
  path: 'course',
  name: 'Course',
  component: () => import('@/views/Course.vue'),
  meta: { title: '课程表' },
}
```

### 3.7 前端 API 封装

在 `frontend/src/api/course.js` 中（目前已存在空文件）：

```js
// GET    /api/v1/courses          — 分页列表
// GET    /api/v1/courses/{id}     — 详情
// POST   /api/v1/courses          — 新增
// PUT    /api/v1/courses/{id}     — 更新
// DELETE /api/v1/courses/{id}     — 删除
// DELETE /api/v1/courses/batch    — 批量删除
// GET    /api/v1/courses/today    — 今日课程

// GET    /api/v1/period-settings  — 获取节次
// PUT    /api/v1/period-settings  — 更新节次
// POST   /api/v1/period-settings/reset — 重置默认
```

---

## 四、测试策略

### 4.1 集成测试（后端）

使用 Spring Boot Test + MockMvc + H2 内存数据库。

**测试用例清单：**

| 编号 | 测试项 | 验证点 |
|------|--------|--------|
| T01 | 新增课程 | 必填字段校验、成功返回课程 VO、userId 自动注入 |
| T02 | 新增课程 — 部分字段缺失 | name 为空返回 400、dayOfWeek 为空返回 400 |
| T03 | 查询课程列表 | 分页正常、semester 过滤生效、用户隔离 |
| T04 | 查询课程详情 | 正常返回、不存在返回 404、跨用户返回 404 |
| T05 | 更新课程 | 正常更新、跨用户更新返回 404 |
| T06 | 删除课程 | 正常删除、跨用户删除返回 404 |
| T07 | 批量删除 | 全部删除成功、部分跨用户只删自己的 |
| T08 | 今日课程 | 返回当天有课的课程列表 |
| T09 | 冲突检测 | 同时段重叠课程返回冲突列表 |
| T10 | 节次设置懒初始化 | 首次请求自动创建 12 节、再次请求不重复创建 |
| T11 | 节次设置更新 | 批量更新成功、user_id 隔离 |
| T12 | 节次设置重置 | 恢复默认 12 节，旧数据被替换 |
| T13 | 用户隔离 | 用户 A 无法访问用户 B 的课程和节次（所有接口交叉测试） |
| T14 | 学期隔离 | 不同学期课程互不干扰 |

### 4.2 前端测试（可选）

- 组件渲染测试（网格/列表/弹窗/空状态）
- 如有时间，加 stub API 的交互测试

---

## 五、开发顺序（按后端优先原则）

1. **创建 `youshu-course` Maven 模块** — pom.xml、目录结构
2. **后端实体 + Mapper** — Course、PeriodSetting 实体，MyBatis-Plus Mapper + JSON 类型处理器
3. **后端 Service + Controller** — CRUD + 节次懒初始化 + 冲突检测 + 集成测试
4. **前端 API 层** — `api/course.js` 封装所有接口
5. **前端 Pinia Store** — `useCourseStore`
6. **前端组件开发** — 按优先级：CourseEditDialog → CourseGridView → CourseListView → PeriodSettingPanel → 主页面 Course.vue
7. **联调验证** — 全流程走通

---

## 六、设计决策记录

| 决策项 | 选择 | 原因 |
|--------|------|------|
| 节次模板 | 懒初始化默认 12 节 + 用户可编辑 | 开箱即用，同时保留灵活性 |
| 学期管理 | 自动计算 + 手动切换 | 减少手动操作，适配标准学期 |
| 网格单元格 | 合并跨节次单元格 | 视觉干净，一眼看出连排课程 |
| 周数体现 | 网格过滤 + 卡片周数标注 | 既能看周数信息又不让网格冗余 |
| 列表视图 | 同页 Tab 切换 | 批量管理方便，不增加路由复杂度 |
| 颜色标签 | 10 色预设色盘 | 足够覆盖各类课程，避免选择疲劳 |
| 冲突检测 | 警告但允许保存 | 实际场景中可能有合理的同时段课程 |
| 批量删除 | 校验全部归属后删除 | 安全优先，防止误删他人数据 |

---

## 七、不在此范围

- 上课提醒（Phase 3 浏览器通知）
- 考试倒计时（Phase 3）
- 课程表拖拽调整（不做）
- 课表导入/OCR（明确不做）
- 移动端适配（Phase 3）
