# 记账模块详细设计文档

> 版本：v1.0 | 日期：2026-07-05 | Phase 1.5

---

## 一、模块概览

记账模块是有数 (YouShu) Phase 1 MVP 的第三大核心模块，提供账单记录、分类管理、统计分析和固定支出自动生成功能。

**核心数据表**：`bill`、`category`、`fixed_expense`（已在 V1 中建好）+ 新增 `bill_template`（快速记账模板）

---

## 二、数据库设计

### 2.1 现有表（V1__init_schema.sql）

三张核心表已在 V1 迁移脚本中建好，无需修改：

| 表 | 说明 | 记录数预期 |
|------|------|-----------|
| `bill` | 账单记录 | 每用户每月 50-200 条 |
| `category` | 分类（6 条系统预设 + 用户自定义） | 全局 ~6 系统 + 每用户 0-10 自定义 |
| `fixed_expense` | 固定支出配置 | 每用户 0-10 条 |

### 2.2 新增表：bill_template

用于保存用户手动创建的快速记账模板。**自动推荐从历史账单纯实时计算，不存表。**

```sql
-- V3__add_bill_template.sql
CREATE TABLE `bill_template` (
    `id`            BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `user_id`       BIGINT          NOT NULL                 COMMENT '所属用户',
    `name`          VARCHAR(50)     NOT NULL                 COMMENT '模板名称',
    `amount`        DECIMAL(10,2)   NOT NULL                 COMMENT '默认金额',
    `category_id`   BIGINT          NOT NULL                 COMMENT '分类 ID',
    `sort_order`    INT             NOT NULL DEFAULT 0       COMMENT '排序序号',
    `created_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_bill_template_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='快速记账模板';
```

### 2.3 实体映射注意

与现有模块一致：
- `@TableName` 使用反引号包裹表名，兼容 H2 测试
- 所有查询带 `user_id` 过滤
- `created_at` 由数据库默认值填充

---

## 三、后端 API 设计

### 3.1 BillController — 账单 CRUD + 统计

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/v1/bills` | 账单分页列表，支持 `?month=2026-07&categoryId=1&page=1&pageSize=20` |
| POST | `/api/v1/bills` | 记一笔 |
| PUT | `/api/v1/bills/{id}` | 修改账单（仅手动来源的） |
| DELETE | `/api/v1/bills/{id}` | 删除账单 |
| GET | `/api/v1/bills/stats` | 统计数据，支持 `?type=month&date=2026-07` 或 `?type=week&date=2026-07-05` |

**GET /bills/stats 返回结构**：
```json
{
  "totalExpense": 2450.00,
  "totalCount": 35,
  "avgDaily": 81.67,
  "categoryBreakdown": [
    { "categoryId": 1, "categoryName": "餐饮", "amount": 980, "percentage": 40, "color": "#E74C3C", "icon": "🍜" }
  ],
  "dailyTrend": [
    { "date": "2026-07-01", "amount": 85.5 },
    { "date": "2026-07-02", "amount": 120.0 }
  ]
}
```

### 3.2 CategoryController — 分类管理

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/v1/categories` | 分类列表（系统预设 + 用户自定义，合并返回） |
| POST | `/api/v1/categories` | 新增自定义分类 |
| PUT | `/api/v1/categories/{id}` | 编辑分类（仅自定义） |
| DELETE | `/api/v1/categories/{id}` | 删除分类（仅自定义、未被引用） |

### 3.3 FixedExpenseController — 固定支出管理

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/v1/fixed-expenses` | 列表 |
| POST | `/api/v1/fixed-expenses` | 创建 |
| PUT | `/api/v1/fixed-expenses/{id}` | 更新 |
| PATCH | `/api/v1/fixed-expenses/{id}/toggle` | 启用/暂停 |
| DELETE | `/api/v1/fixed-expenses/{id}` | 删除 |

### 3.4 BillTemplateController — 快速记账模板

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/v1/bill-templates` | 模板列表（手动模板 + 自动推荐融合，去重） |
| POST | `/api/v1/bill-templates` | 保存为模板 |
| DELETE | `/api/v1/bill-templates/{id}` | 删除模板 |

---

## 四、后端文件清单

```
youshu-bill/src/main/java/com/youshu/bill/
├── entity/
│   ├── Bill.java              (已有空目录)
│   ├── Category.java          (已有空目录)
│   ├── FixedExpense.java      (已有空目录)
│   └── BillTemplate.java      [新增]
├── mapper/
│   ├── BillMapper.java
│   ├── CategoryMapper.java
│   ├── FixedExpenseMapper.java
│   └── BillTemplateMapper.java
├── model/dto/
│   ├── BillRequest.java       — 创建/更新账单
│   ├── BillVO.java            — 账单响应（含分类信息）
│   ├── BillStatsVO.java       — 统计响应
│   ├── BillStatsVO.CategoryBreakdown — 内嵌类
│   ├── BillStatsVO.DailyTrend       — 内嵌类
│   ├── CategoryRequest.java
│   ├── CategoryVO.java
│   ├── FixedExpenseRequest.java
│   ├── FixedExpenseVO.java
│   ├── BillTemplateRequest.java
│   └── BillTemplateVO.java   — 含 source 字段（MANUAL / AUTO_RECOMMEND）
├── service/
│   ├── BillService.java       — 账单 CRUD
│   ├── CategoryService.java   — 分类管理
│   ├── FixedExpenseService.java — 固定支出
│   ├── BillStatsService.java  — 统计计算
│   └── BillTemplateService.java — 模板 + 自动推荐
├── controller/
│   ├── BillController.java
│   ├── CategoryController.java
│   ├── FixedExpenseController.java
│   └── BillTemplateController.java
└── scheduler/
    ├── FixedExpenseScheduler.java       — 每天 00:10 定时生成
    └── FixedExpenseLoginTrigger.java    — 登录兜底补生成
```

**需修改**：
- `youshu-bill/pom.xml` — 补充 Knife4j 依赖（参考 youshu-plan/pom.xml）
- `youshu-web/pom.xml` — 确认已依赖 youshu-bill

---

## 五、关键机制设计

### 5.1 固定支出自动生成

**方式一：定时任务（主力）**

```java
@Component
@Slf4j
public class FixedExpenseScheduler {
    @Scheduled(cron = "0 10 0 * * ?")  // 每天 00:10
    public void generateFixedBills() {
        // 1. 查询所有 is_active = true 的 FixedExpense
        // 2. 筛选 day_of_month 匹配今天日期的
        // 3. 去重检查：按 (user_id, fixed_expense_id, DATE(date)) 查 bill 是否存在
        // 4. 批量生成 Bill 记录（source = AUTO, fixed_expense_id = 对应的 ID）
        // 5. log 生成数量
    }
}
```

**方式二：登录兜底（防遗漏）**

```java
@Component
@Slf4j
public class FixedExpenseLoginTrigger {
    @EventListener(AuthenticationSuccessEvent.class)
    public void onLogin(AuthenticationSuccessEvent event) {
        // 1. 从 SecurityContext 获取 userId
        // 2. 查询该用户本月是否有 AUTO 来源账单
        // 3. 如果没有 → 检查所有启用的 fixed_expense
        // 4. 补生成本月应有但遗漏的 AUTO 账单（去重保护）
    }
}
```

**去重索引**：`UNIQUE KEY uk_bill_fixed (user_id, fixed_expense_id, date)` — 实际通过代码层检查 `SELECT COUNT(*) FROM bill WHERE user_id=? AND fixed_expense_id=? AND DATE(date)=?`

### 5.2 快速记账自动推荐

`GET /bill-templates` 返回融合列表：

1. **手动模板**（source=MANUAL）：从 `bill_template` 表查询，按 `sort_order` 排序
2. **自动推荐**（source=AUTO_RECOMMEND）：查询用户最近 30 天最高频的 `(amount, category_id)` 组合，取前 5 个
3. **融合去重**：自动推荐中与手动模板 `(amount, category_id)` 相同的跳过
4. **最终展示**：手动模板排在前面，自动推荐标签为"常用"

### 5.3 统计计算

在 `BillStatsService` 中实现：

- **月统计** (`type=month`)：
  - 总支出：`SELECT SUM(amount) FROM bill WHERE user_id=? AND DATE_FORMAT(date,'%Y-%m')=?`
  - 分类占比：`SELECT category_id, SUM(amount) FROM bill WHERE ... GROUP BY category_id`，关联 category 表取名称/颜色/图标
  - 每日趋势：`SELECT DATE(date), SUM(amount) FROM bill WHERE ... GROUP BY DATE(date) ORDER BY date`

- **周统计** (`type=week`)：同理，日期范围改为 `date BETWEEN ? AND ?`（周一~周日）

### 5.4 数据安全

- `userId` 一律从 `UserContext` 获取，前端不传、Controller 不接收
- 删除分类时校验：系统预设禁止删除、有账单引用的自定义分类禁止删除（或提示迁移）
- 自动生成的账单不可手动修改/删除 `source` 字段

---

## 六、前端设计

### 6.1 页面布局（上下布局）

```
┌──────────────────────────────────────────────────┐
│  💰 记账                    [ 月 ▼] [记一笔 +]    │  ← 工具栏
├──────────────────────────────────────────────────┤
│  ┌──────────────┐  ┌──────────┐  ┌────────────┐  │
│  │ 本月总支出     │  │ 分类饼图  │  │  周趋势折线  │  │  ← 统计区
│  │  ¥2,450.00   │  │  (ECharts)│  │  (ECharts) │  │
│  │  35 笔 · 日均82│  │          │  │           │  │
│  └──────────────┘  └──────────┘  └────────────┘  │
├──────────────────────────────────────────────────┤
│  ┌──── 快速记账模板 ─────────────────────┐        │
│  │ [🍜午饭 30] [🚌通勤 4] [☕咖啡 18] ...│        │  ← 快速记账条
│  └──────────────────────────────────────┘        │
├──────────────────────────────────────────────────┤
│  📅 7月5日 今天                         ¥135.50 │
│  ├ 🍜 午饭    餐饮    12:30         ¥30.00 [···]│  ← 按日期分组
│  ├ 🚌 地铁    交通    08:15          ¥4.00 [···]│
│  ├ ☕ 咖啡    餐饮    15:00        ¥101.50 [···]│
│  ─────────────────────────────────────────────── │
│  📅 7月4日 昨天                          ¥85.00 │
│  ├ 🛒 日用品  购物    14:20         ¥85.00 [···]│
│  ...                                             │
└──────────────────────────────────────────────────┘
```

### 6.2 组件树

```
Bill.vue (主页面)
├── BillStatsPanel.vue      — 统计区三块（总支出数字 + 饼图 + 趋势图）
├── QuickBillBar.vue         — 快速记账模板横条
├── BillListGroup.vue        — 按日期分组渲染账单列表
└── BillFormDialog.vue       — 记一笔/编辑弹窗
    └── (quick template fields)
```

### 6.3 前端文件清单

```
frontend/src/
├── api/bill.js                  — 完整 API 封装（重写现有空壳）
├── stores/bill.js               — Pinia Store（新增）
├── views/Bill.vue               — 主页面（完全重写占位页）
├── components/bill/
│   ├── BillStatsPanel.vue       — 统计面板
│   ├── QuickBillBar.vue         — 快速记账模板条
│   ├── BillListGroup.vue        — 按日期分组的账单列表
│   └── BillFormDialog.vue       — 记一笔/编辑弹窗
└── composables/useBillStats.js  — ECharts 图表数据封装（新增）
```

### 6.4 交互细节

- **记一笔弹窗**：金额（必填，数字输入）+ 分类（必选，下拉）+ 日期（默认今天，可改）+ 备注（选填）+ 标签（选填）+ 「保存为模板」复选框
- **快速记账模板条**：横向滚动，点击模板弹出确认框（确认日期 + 金额 + 分类）→ 一键创建
- **账单列表项**：左图标（分类图标），中（备注 + 分类名 + 时间），右金额，右侧更多按钮（编辑/删除）
- **月/周切换**：工具栏下拉，切换后统计区 + 列表同步刷新
- **编辑限制**：自动生成（AUTO）的账单禁止编辑金额/分类，只可改备注

### 6.5 Bill Store 设计

```js
// stores/bill.js
{
  state: {
    currentView: 'month',       // 'month' | 'week'
    currentDate: '2026-07',     // 当前查看的年月或日期
    bills: [],                  // 当前账期账单列表
    stats: null,                // 统计数据
    categories: [],             // 分类列表
    templates: [],              // 快速记账模板
    loading: false
  },
  actions: {
    fetchBills(params),
    fetchStats(params),
    createBill(data),
    updateBill(id, data),
    deleteBill(id),
    fetchCategories(),
    createCategory(data),
    deleteCategory(id),
    fetchTemplates(),
    createTemplate(data),
    deleteTemplate(id),
    // Fixed expense
    fetchFixedExpenses(),
    createFixedExpense(data),
    updateFixedExpense(id, data),
    toggleFixedExpense(id),
    deleteFixedExpense(id),
  }
}
```

---

## 七、集成测试

位置：`youshu-web/src/test/java/com/youshu/BillControllerTest.java`

参考 `PlanControllerTest.java` 模式，覆盖：

| # | 测试用例 | 类型 |
|---|---------|------|
| 1 | 创建账单 — 正常 | 正向 |
| 2 | 创建账单 — 金额为空 | 校验 |
| 3 | 创建账单 — 分类不存在 | 边界 |
| 4 | 查询账单列表 — 按月筛选 | 正向 |
| 5 | 查询账单列表 — 按分类筛选 | 正向 |
| 6 | 更新账单 | 正向 |
| 7 | 更新他人账单 — 应 403/404 | 鉴权 |
| 8 | 删除账单 | 正向 |
| 9 | 获取统计 — 月统计 | 正向 |
| 10 | 获取统计 — 周统计 | 正向 |
| 11 | 获取分类列表 — 含系统预设 | 正向 |
| 12 | 新增自定义分类 | 正向 |
| 13 | 删除系统预设分类 — 应拒绝 | 边界 |
| 14 | 获取固定支出列表 | 正向 |
| 15 | 创建固定支出 | 正向 |
| 16 | 暂停/启用固定支出 | 正向 |
| 17 | 获取快速记账模板 — 含自动推荐 | 正向 |
| 18 | 保存/删除手动模板 | 正向 |

---

## 八、实现顺序

遵循后端优先原则：

1. **Flyway 迁移** — V3__add_bill_template.sql
2. **Entity** — Bill, Category, FixedExpense, BillTemplate
3. **Mapper** — 4 个 Mapper 接口
4. **DTO** — Request/Response/VO 类
5. **Service** — BillService → CategoryService → FixedExpenseService → BillStatsService → BillTemplateService
6. **Controller** — 4 个 Controller
7. **Scheduler** — FixedExpenseScheduler + LoginTrigger
8. **编译验证** — `mvn install -DskipTests`
9. **集成测试** — BillControllerTest
10. **前端 API 层** — 重写 bill.js
11. **前端 Store** — bill.js Store
12. **前端组件** — StatsPanel → QuickBillBar → BillListGroup → BillFormDialog → Bill.vue
13. **手动验证** — 前后端联调 → commit
