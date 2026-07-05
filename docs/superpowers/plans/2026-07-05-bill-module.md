# 记账模块实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 完整实现记账模块——账单 CRUD、分类管理、月/周统计、固定支出自动生成、快速记账模板，以及前端记账页面（统计图表 + 按日期分组列表 + 记一笔弹窗 + 快速记账条）。

**Architecture:** 后端遵循现有 Maven 多模块模式（Entity → Mapper → Service 接口+实现 → Controller），前端遵循 Vue 3 + Pinia + Element Plus + ECharts 组件化模式。后端优先，接口通过 Knife4j 调试后再写前端。

**Tech Stack:** Java 17 + Spring Boot 3.x + MyBatis-Plus + Flyway + H2 (测试) + Vue 3 + Pinia + Element Plus + ECharts + Day.js

**Spec:** `docs/superpowers/specs/2026-07-05-bill-module-design.md`

## Global Constraints

- userId 从 `UserContext.getUserId()` 获取，前端不传
- `@TableName` 使用反引号包裹表名（H2 + MySQL 兼容）
- Controller 统一 `@RequestMapping("/api/v1")`，`@RequiredArgsConstructor`
- VO 使用 `@Builder`，Service 使用 `interface + @Service impl`
- 业务校验异常抛 `BusinessException`，返回 HTTP 200
- `@Transactional` 在 Service impl 的写方法上
- 新模块含 Controller 必须加 Knife4j 依赖
- Flyway 脚本不可修改已提交文件，新增 `V3__` 前缀

---

### Task 1: Flyway 迁移 — V3__add_bill_template.sql

**Files:**
- Create: `backend/youshu-web/src/main/resources/db/migration/V3__add_bill_template.sql`
- Modify: `backend/youshu-web/src/test/resources/sql/schema-h2.sql`

**Interfaces:**
- Produces: `bill_template` 表供 Task 2 Entity 映射

- [ ] **Step 1: 创建 Flyway V3 迁移脚本**

```sql
-- V3__add_bill_template.sql
-- 快速记账模板表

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

- [ ] **Step 2: 更新 H2 测试 schema**

在 `schema-h2.sql` 文件末尾追加：

```sql
-- 10. 快速记账模板表
CREATE TABLE IF NOT EXISTS `bill_template` (
    `id`            BIGINT          AUTO_INCREMENT PRIMARY KEY,
    `user_id`       BIGINT          NOT NULL,
    `name`          VARCHAR(50)     NOT NULL,
    `amount`        DECIMAL(10,2)   NOT NULL,
    `category_id`   BIGINT          NOT NULL,
    `sort_order`    INT             NOT NULL DEFAULT 0,
    `created_at`    TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP
);
```

- [ ] **Step 3: Commit**

```bash
git add backend/youshu-web/src/main/resources/db/migration/V3__add_bill_template.sql backend/youshu-web/src/test/resources/sql/schema-h2.sql
git commit -m "feat(bill): add bill_template table migration"
```

---

### Task 2: Entity — Bill, Category, FixedExpense, BillTemplate

**Files:**
- Create: `backend/youshu-bill/src/main/java/com/youshu/bill/entity/Bill.java`
- Create: `backend/youshu-bill/src/main/java/com/youshu/bill/entity/Category.java`
- Create: `backend/youshu-bill/src/main/java/com/youshu/bill/entity/FixedExpense.java`
- Create: `backend/youshu-bill/src/main/java/com/youshu/bill/entity/BillTemplate.java`

**Interfaces:**
- Produces: 4 个 Entity POJO 供 Mapper (Task 3) 和 Service (Task 5) 使用

- [ ] **Step 1: 创建 Bill.java**

```java
package com.youshu.bill.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 账单记录实体
 */
@Data
@TableName("`bill`")
public class Bill {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属用户 */
    private Long userId;

    /** 金额 */
    private BigDecimal amount;

    /** 分类 ID */
    private Long categoryId;

    /** 日期 */
    private LocalDate date;

    /** 备注 */
    private String remark;

    /** 类型：EXPENSE / INCOME */
    private String billType;

    /** 自定义标签（JSON 数组字符串） */
    private String tags;

    /** 来源：MANUAL / AUTO */
    private String source;

    /** 关联的固定支出 ID（自动生成时） */
    private Long fixedExpenseId;

    /** 创建时间 */
    private LocalDateTime createdAt;
}
```

- [ ] **Step 2: 创建 Category.java**

```java
package com.youshu.bill.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 分类实体
 */
@Data
@TableName("`category`")
public class Category {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属用户（NULL = 系统预设） */
    private Long userId;

    /** 分类名称 */
    private String name;

    /** 图标 */
    private String icon;

    /** 颜色 */
    private String color;

    /** 排序 */
    private Integer sortOrder;

    /** 是否为系统预设 */
    private Boolean isSystem;
}
```

- [ ] **Step 3: 创建 FixedExpense.java**

```java
package com.youshu.bill.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 固定支出实体
 */
@Data
@TableName("`fixed_expense`")
public class FixedExpense {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属用户 */
    private Long userId;

    /** 金额 */
    private BigDecimal amount;

    /** 分类 ID */
    private Long categoryId;

    /** 名称，如"话费" */
    private String name;

    /** 每月几号生成 */
    private Integer dayOfMonth;

    /** 是否启用 */
    private Boolean isActive;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private LocalDateTime createdAt;
}
```

- [ ] **Step 4: 创建 BillTemplate.java**

```java
package com.youshu.bill.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 快速记账模板实体
 */
@Data
@TableName("`bill_template`")
public class BillTemplate {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属用户 */
    private Long userId;

    /** 模板名称 */
    private String name;

    /** 默认金额 */
    private BigDecimal amount;

    /** 分类 ID */
    private Long categoryId;

    /** 排序序号 */
    private Integer sortOrder;

    /** 创建时间 */
    private LocalDateTime createdAt;
}
```

- [ ] **Step 5: Commit**

```bash
git add backend/youshu-bill/src/main/java/com/youshu/bill/entity/
git commit -m "feat(bill): add Bill, Category, FixedExpense, BillTemplate entities"
```

---

### Task 3: Mapper — 4 个 Mapper 接口

**Files:**
- Create: `backend/youshu-bill/src/main/java/com/youshu/bill/mapper/BillMapper.java`
- Create: `backend/youshu-bill/src/main/java/com/youshu/bill/mapper/CategoryMapper.java`
- Create: `backend/youshu-bill/src/main/java/com/youshu/bill/mapper/FixedExpenseMapper.java`
- Create: `backend/youshu-bill/src/main/java/com/youshu/bill/mapper/BillTemplateMapper.java`

**Interfaces:**
- Produces: Mapper 接口供 Service (Task 5) 注入使用

- [ ] **Step 1: 创建 4 个 Mapper 接口**

```java
// BillMapper.java
package com.youshu.bill.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.youshu.bill.entity.Bill;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface BillMapper extends BaseMapper<Bill> {
}
```

```java
// CategoryMapper.java
package com.youshu.bill.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.youshu.bill.entity.Category;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CategoryMapper extends BaseMapper<Category> {
}
```

```java
// FixedExpenseMapper.java
package com.youshu.bill.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.youshu.bill.entity.FixedExpense;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface FixedExpenseMapper extends BaseMapper<FixedExpense> {
}
```

```java
// BillTemplateMapper.java
package com.youshu.bill.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.youshu.bill.entity.BillTemplate;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface BillTemplateMapper extends BaseMapper<BillTemplate> {
}
```

- [ ] **Step 2: Commit**

```bash
git add backend/youshu-bill/src/main/java/com/youshu/bill/mapper/
git commit -m "feat(bill): add BillMapper, CategoryMapper, FixedExpenseMapper, BillTemplateMapper"
```

---

### Task 4: DTO — Request/Response/VO 类

**Files:**
- Create: `backend/youshu-bill/src/main/java/com/youshu/bill/model/dto/BillRequest.java`
- Create: `backend/youshu-bill/src/main/java/com/youshu/bill/model/dto/BillVO.java`
- Create: `backend/youshu-bill/src/main/java/com/youshu/bill/model/dto/BillStatsVO.java`
- Create: `backend/youshu-bill/src/main/java/com/youshu/bill/model/dto/CategoryRequest.java`
- Create: `backend/youshu-bill/src/main/java/com/youshu/bill/model/dto/CategoryVO.java`
- Create: `backend/youshu-bill/src/main/java/com/youshu/bill/model/dto/FixedExpenseRequest.java`
- Create: `backend/youshu-bill/src/main/java/com/youshu/bill/model/dto/FixedExpenseVO.java`
- Create: `backend/youshu-bill/src/main/java/com/youshu/bill/model/dto/BillTemplateRequest.java`
- Create: `backend/youshu-bill/src/main/java/com/youshu/bill/model/dto/BillTemplateVO.java`

**Interfaces:**
- Produces: DTO 类型供 Service (Task 5) 和 Controller (Task 6) 使用

- [ ] **Step 1: 创建 BillRequest.java**

```java
package com.youshu.bill.model.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 账单创建/更新请求
 */
@Data
public class BillRequest {

    @NotNull(message = "金额不能为空")
    @DecimalMin(value = "0.01", message = "金额必须大于 0")
    private BigDecimal amount;

    @NotNull(message = "分类不能为空")
    private Long categoryId;

    private LocalDate date;

    @Size(max = 200, message = "备注不能超过 200 字")
    private String remark;

    private String tags;

    /** 保存为快速记账模板 */
    private Boolean saveAsTemplate;
}
```

- [ ] **Step 2: 创建 BillVO.java**

```java
package com.youshu.bill.model.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 账单视图
 */
@Data
@Builder
public class BillVO {

    private Long id;
    private Long userId;
    private BigDecimal amount;
    private Long categoryId;
    private String categoryName;
    private String categoryIcon;
    private String categoryColor;
    private LocalDate date;
    private String remark;
    private String billType;
    private String tags;
    private String source;
    private Long fixedExpenseId;
    private LocalDateTime createdAt;
}
```

- [ ] **Step 3: 创建 BillStatsVO.java**

```java
package com.youshu.bill.model.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 账单统计视图
 */
@Data
@Builder
public class BillStatsVO {

    private BigDecimal totalExpense;
    private Integer totalCount;
    private BigDecimal avgDaily;
    private List<CategoryBreakdown> categoryBreakdown;
    private List<DailyTrend> dailyTrend;

    @Data
    @Builder
    public static class CategoryBreakdown {
        private Long categoryId;
        private String categoryName;
        private String icon;
        private String color;
        private BigDecimal amount;
        private Double percentage;
    }

    @Data
    @Builder
    public static class DailyTrend {
        private String date;
        private BigDecimal amount;
    }
}
```

- [ ] **Step 4: 创建 CategoryRequest.java**

```java
package com.youshu.bill.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 分类创建/更新请求
 */
@Data
public class CategoryRequest {

    @NotBlank(message = "分类名称不能为空")
    @Size(max = 50, message = "分类名称不能超过 50 字")
    private String name;

    private String icon;
    private String color;
}
```

- [ ] **Step 5: 创建 CategoryVO.java**

```java
package com.youshu.bill.model.dto;

import lombok.Builder;
import lombok.Data;

/**
 * 分类视图
 */
@Data
@Builder
public class CategoryVO {

    private Long id;
    private String name;
    private String icon;
    private String color;
    private Integer sortOrder;
    private Boolean isSystem;
}
```

- [ ] **Step 6: 创建 FixedExpenseRequest.java**

```java
package com.youshu.bill.model.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 固定支出创建/更新请求
 */
@Data
public class FixedExpenseRequest {

    @NotNull(message = "金额不能为空")
    @DecimalMin(value = "0.01", message = "金额必须大于 0")
    private BigDecimal amount;

    @NotNull(message = "分类不能为空")
    private Long categoryId;

    @NotBlank(message = "名称不能为空")
    @Size(max = 100, message = "名称不能超过 100 字")
    private String name;

    @NotNull(message = "生成日期不能为空")
    @Min(value = 1, message = "日期必须在 1-28 之间")
    @Max(value = 28, message = "日期必须在 1-28 之间")
    private Integer dayOfMonth;

    @Size(max = 200, message = "备注不能超过 200 字")
    private String remark;
}
```

- [ ] **Step 7: 创建 FixedExpenseVO.java**

```java
package com.youshu.bill.model.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 固定支出视图
 */
@Data
@Builder
public class FixedExpenseVO {

    private Long id;
    private BigDecimal amount;
    private Long categoryId;
    private String categoryName;
    private String categoryIcon;
    private String name;
    private Integer dayOfMonth;
    private Boolean isActive;
    private String remark;
    private LocalDateTime createdAt;
}
```

- [ ] **Step 8: 创建 BillTemplateRequest.java**

```java
package com.youshu.bill.model.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 快速记账模板创建请求
 */
@Data
public class BillTemplateRequest {

    @NotBlank(message = "模板名称不能为空")
    @Size(max = 50, message = "模板名称不能超过 50 字")
    private String name;

    @NotNull(message = "金额不能为空")
    @DecimalMin(value = "0.01", message = "金额必须大于 0")
    private BigDecimal amount;

    @NotNull(message = "分类不能为空")
    private Long categoryId;
}
```

- [ ] **Step 9: 创建 BillTemplateVO.java**

```java
package com.youshu.bill.model.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 快速记账模板视图
 */
@Data
@Builder
public class BillTemplateVO {

    private Long id;
    private String name;
    private BigDecimal amount;
    private Long categoryId;
    private String categoryName;
    private String categoryIcon;
    private String categoryColor;
    private String source;  // MANUAL / AUTO_RECOMMEND
}
```

- [ ] **Step 10: Commit**

```bash
git add backend/youshu-bill/src/main/java/com/youshu/bill/model/
git commit -m "feat(bill): add DTOs (Bill/Category/FixedExpense/Template Request + VO)"
```

---

### Task 5: Service — 接口 + 实现

**Files:**
- Create: `backend/youshu-bill/src/main/java/com/youshu/bill/service/BillService.java`
- Create: `backend/youshu-bill/src/main/java/com/youshu/bill/service/impl/BillServiceImpl.java`
- Create: `backend/youshu-bill/src/main/java/com/youshu/bill/service/CategoryService.java`
- Create: `backend/youshu-bill/src/main/java/com/youshu/bill/service/impl/CategoryServiceImpl.java`
- Create: `backend/youshu-bill/src/main/java/com/youshu/bill/service/FixedExpenseService.java`
- Create: `backend/youshu-bill/src/main/java/com/youshu/bill/service/impl/FixedExpenseServiceImpl.java`
- Create: `backend/youshu-bill/src/main/java/com/youshu/bill/service/BillStatsService.java`
- Create: `backend/youshu-bill/src/main/java/com/youshu/bill/service/impl/BillStatsServiceImpl.java`
- Create: `backend/youshu-bill/src/main/java/com/youshu/bill/service/BillTemplateService.java`
- Create: `backend/youshu-bill/src/main/java/com/youshu/bill/service/impl/BillTemplateServiceImpl.java`

**Interfaces:**
- Consumes: `BillMapper`, `CategoryMapper`, `FixedExpenseMapper`, `BillTemplateMapper` (Task 3); DTOs (Task 4)
- Produces: Service 接口供 Controller (Task 6) 注入

- [ ] **Step 1: 创建 BillService 接口**

```java
package com.youshu.bill.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.youshu.bill.model.dto.BillRequest;
import com.youshu.bill.model.dto.BillVO;

/**
 * 账单服务接口
 */
public interface BillService {

    /** 分页查询账单列表，按月/分类筛选 */
    Page<BillVO> listBills(String month, Long categoryId, int page, int pageSize);

    /** 创建账单 */
    BillVO createBill(BillRequest request);

    /** 更新账单（仅手动来源） */
    BillVO updateBill(Long id, BillRequest request);

    /** 删除账单 */
    void deleteBill(Long id);
}
```

- [ ] **Step 2: 创建 BillServiceImpl.java**

```java
package com.youshu.bill.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.plugins.pagination.PageDTO;
import com.youshu.bill.entity.Bill;
import com.youshu.bill.entity.Category;
import com.youshu.bill.mapper.BillMapper;
import com.youshu.bill.mapper.CategoryMapper;
import com.youshu.bill.model.dto.BillRequest;
import com.youshu.bill.model.dto.BillVO;
import com.youshu.bill.service.BillService;
import com.youshu.common.exception.BusinessException;
import com.youshu.security.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class BillServiceImpl implements BillService {

    private final BillMapper billMapper;
    private final CategoryMapper categoryMapper;

    @Override
    public Page<BillVO> listBills(String month, Long categoryId, int page, int pageSize) {
        Long userId = UserContext.getUserId();
        LambdaQueryWrapper<Bill> wrapper = new LambdaQueryWrapper<Bill>()
                .eq(Bill::getUserId, userId)
                .eq(Bill::getBillType, "EXPENSE");

        // 按月筛选：date >= 当月1日 AND date < 下月1日
        if (month != null && month.matches("\\d{4}-\\d{2}")) {
            LocalDate start = LocalDate.parse(month + "-01");
            LocalDate end = start.plusMonths(1);
            wrapper.ge(Bill::getDate, start).lt(Bill::getDate, end);
        }

        // 按分类筛选
        if (categoryId != null) {
            wrapper.eq(Bill::getCategoryId, categoryId);
        }

        wrapper.orderByDesc(Bill::getDate).orderByDesc(Bill::getCreatedAt);

        Page<Bill> result = billMapper.selectPage(PageDTO.of(page, pageSize), wrapper);

        List<BillVO> vos = result.getRecords().stream()
                .map(this::toVO)
                .collect(Collectors.toList());

        Page<BillVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        voPage.setRecords(vos);
        return voPage;
    }

    @Override
    @Transactional
    public BillVO createBill(BillRequest request) {
        Long userId = UserContext.getUserId();
        Bill bill = new Bill();
        bill.setUserId(userId);
        bill.setAmount(request.getAmount());
        bill.setCategoryId(request.getCategoryId());
        bill.setDate(request.getDate() != null ? request.getDate() : LocalDate.now());
        bill.setRemark(request.getRemark());
        bill.setTags(request.getTags());
        bill.setBillType("EXPENSE");
        bill.setSource("MANUAL");
        bill.setCreatedAt(LocalDateTime.now());

        billMapper.insert(bill);
        log.info("账单创建: userId={}, billId={}, amount={}", userId, bill.getId(), bill.getAmount());
        return toVO(bill);
    }

    @Override
    @Transactional
    public BillVO updateBill(Long id, BillRequest request) {
        Bill bill = getOwnedBill(id);
        if ("AUTO".equals(bill.getSource())) {
            throw new BusinessException("自动生成的账单不能修改金额和分类");
        }

        bill.setAmount(request.getAmount());
        bill.setCategoryId(request.getCategoryId());
        if (request.getDate() != null) bill.setDate(request.getDate());
        bill.setRemark(request.getRemark());
        bill.setTags(request.getTags());

        billMapper.updateById(bill);
        return toVO(bill);
    }

    @Override
    @Transactional
    public void deleteBill(Long id) {
        Bill bill = getOwnedBill(id);
        billMapper.deleteById(id);
        log.info("账单删除: billId={}", id);
    }

    // ========== 私有方法 ==========

    private Bill getOwnedBill(Long id) {
        Long userId = UserContext.getUserId();
        Bill bill = billMapper.selectById(id);
        if (bill == null) {
            throw new BusinessException(404, "账单不存在");
        }
        if (!bill.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权访问该账单");
        }
        return bill;
    }

    private BillVO toVO(Bill bill) {
        Category category = categoryMapper.selectById(bill.getCategoryId());
        return BillVO.builder()
                .id(bill.getId())
                .userId(bill.getUserId())
                .amount(bill.getAmount())
                .categoryId(bill.getCategoryId())
                .categoryName(category != null ? category.getName() : "未分类")
                .categoryIcon(category != null ? category.getIcon() : "📦")
                .categoryColor(category != null ? category.getColor() : "#95A5A6")
                .date(bill.getDate())
                .remark(bill.getRemark())
                .billType(bill.getBillType())
                .tags(bill.getTags())
                .source(bill.getSource())
                .fixedExpenseId(bill.getFixedExpenseId())
                .createdAt(bill.getCreatedAt())
                .build();
    }
}
```

- [ ] **Step 3: 创建 CategoryService 接口**

```java
package com.youshu.bill.service;

import com.youshu.bill.model.dto.CategoryRequest;
import com.youshu.bill.model.dto.CategoryVO;

import java.util.List;

/**
 * 分类服务接口
 */
public interface CategoryService {

    /** 获取分类列表（系统预设 + 用户自定义） */
    List<CategoryVO> listCategories();

    /** 创建自定义分类 */
    CategoryVO createCategory(CategoryRequest request);

    /** 更新分类 */
    CategoryVO updateCategory(Long id, CategoryRequest request);

    /** 删除自定义分类 */
    void deleteCategory(Long id);
}
```

- [ ] **Step 4: 创建 CategoryServiceImpl.java**

```java
package com.youshu.bill.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.youshu.bill.entity.Category;
import com.youshu.bill.mapper.CategoryMapper;
import com.youshu.bill.model.dto.CategoryRequest;
import com.youshu.bill.model.dto.CategoryVO;
import com.youshu.bill.service.CategoryService;
import com.youshu.common.exception.BusinessException;
import com.youshu.security.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryMapper categoryMapper;

    @Override
    public List<CategoryVO> listCategories() {
        Long userId = UserContext.getUserId();
        // 系统预设（user_id IS NULL）+ 当前用户自定义
        List<Category> categories = categoryMapper.selectList(
                new LambdaQueryWrapper<Category>()
                        .and(w -> w.isNull(Category::getUserId).or().eq(Category::getUserId, userId))
                        .orderByAsc(Category::getSortOrder)
        );

        return categories.stream()
                .map(c -> CategoryVO.builder()
                        .id(c.getId())
                        .name(c.getName())
                        .icon(c.getIcon())
                        .color(c.getColor())
                        .sortOrder(c.getSortOrder())
                        .isSystem(c.getIsSystem())
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public CategoryVO createCategory(CategoryRequest request) {
        Long userId = UserContext.getUserId();
        Category category = new Category();
        category.setUserId(userId);
        category.setName(request.getName());
        category.setIcon(request.getIcon());
        category.setColor(request.getColor());
        category.setSortOrder(99);
        category.setIsSystem(false);

        categoryMapper.insert(category);
        log.info("自定义分类创建: userId={}, name={}", userId, request.getName());

        return CategoryVO.builder()
                .id(category.getId())
                .name(category.getName())
                .icon(category.getIcon())
                .color(category.getColor())
                .sortOrder(category.getSortOrder())
                .isSystem(category.getIsSystem())
                .build();
    }

    @Override
    @Transactional
    public CategoryVO updateCategory(Long id, CategoryRequest request) {
        Category category = getOwnedCategory(id);
        if (category.getIsSystem()) {
            throw new BusinessException("系统预设分类不能修改");
        }

        category.setName(request.getName());
        category.setIcon(request.getIcon());
        category.setColor(request.getColor());
        categoryMapper.updateById(category);

        return CategoryVO.builder()
                .id(category.getId())
                .name(category.getName())
                .icon(category.getIcon())
                .color(category.getColor())
                .sortOrder(category.getSortOrder())
                .isSystem(category.getIsSystem())
                .build();
    }

    @Override
    @Transactional
    public void deleteCategory(Long id) {
        Category category = getOwnedCategory(id);
        if (category.getIsSystem()) {
            throw new BusinessException("系统预设分类不能删除");
        }
        categoryMapper.deleteById(id);
        log.info("自定义分类删除: id={}, name={}", id, category.getName());
    }

    private Category getOwnedCategory(Long id) {
        Long userId = UserContext.getUserId();
        Category category = categoryMapper.selectById(id);
        if (category == null) {
            throw new BusinessException(404, "分类不存在");
        }
        if (category.getUserId() != null && !category.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权访问该分类");
        }
        return category;
    }
}
```

- [ ] **Step 5: 创建 FixedExpenseService 接口**

```java
package com.youshu.bill.service;

import com.youshu.bill.model.dto.FixedExpenseRequest;
import com.youshu.bill.model.dto.FixedExpenseVO;

import java.util.List;

/**
 * 固定支出服务接口
 */
public interface FixedExpenseService {

    List<FixedExpenseVO> listFixedExpenses();

    FixedExpenseVO createFixedExpense(FixedExpenseRequest request);

    FixedExpenseVO updateFixedExpense(Long id, FixedExpenseRequest request);

    FixedExpenseVO toggleFixedExpense(Long id);

    void deleteFixedExpense(Long id);
}
```

- [ ] **Step 6: 创建 FixedExpenseServiceImpl.java**

```java
package com.youshu.bill.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.youshu.bill.entity.Category;
import com.youshu.bill.entity.FixedExpense;
import com.youshu.bill.mapper.CategoryMapper;
import com.youshu.bill.mapper.FixedExpenseMapper;
import com.youshu.bill.model.dto.FixedExpenseRequest;
import com.youshu.bill.model.dto.FixedExpenseVO;
import com.youshu.bill.service.FixedExpenseService;
import com.youshu.common.exception.BusinessException;
import com.youshu.security.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class FixedExpenseServiceImpl implements FixedExpenseService {

    private final FixedExpenseMapper fixedExpenseMapper;
    private final CategoryMapper categoryMapper;

    @Override
    public List<FixedExpenseVO> listFixedExpenses() {
        Long userId = UserContext.getUserId();
        List<FixedExpense> list = fixedExpenseMapper.selectList(
                new LambdaQueryWrapper<FixedExpense>()
                        .eq(FixedExpense::getUserId, userId)
                        .orderByDesc(FixedExpense::getCreatedAt)
        );
        return list.stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public FixedExpenseVO createFixedExpense(FixedExpenseRequest request) {
        Long userId = UserContext.getUserId();
        FixedExpense fe = new FixedExpense();
        fe.setUserId(userId);
        fe.setAmount(request.getAmount());
        fe.setCategoryId(request.getCategoryId());
        fe.setName(request.getName());
        fe.setDayOfMonth(request.getDayOfMonth());
        fe.setIsActive(true);
        fe.setRemark(request.getRemark());

        fixedExpenseMapper.insert(fe);
        log.info("固定支出创建: userId={}, name={}, amount={}", userId, fe.getName(), fe.getAmount());
        return toVO(fe);
    }

    @Override
    @Transactional
    public FixedExpenseVO updateFixedExpense(Long id, FixedExpenseRequest request) {
        FixedExpense fe = getOwned(id);
        fe.setAmount(request.getAmount());
        fe.setCategoryId(request.getCategoryId());
        fe.setName(request.getName());
        fe.setDayOfMonth(request.getDayOfMonth());
        fe.setRemark(request.getRemark());

        fixedExpenseMapper.updateById(fe);
        return toVO(fe);
    }

    @Override
    @Transactional
    public FixedExpenseVO toggleFixedExpense(Long id) {
        FixedExpense fe = getOwned(id);
        fe.setIsActive(!fe.getIsActive());
        fixedExpenseMapper.updateById(fe);
        log.info("固定支出切换: id={}, isActive={}", id, fe.getIsActive());
        return toVO(fe);
    }

    @Override
    @Transactional
    public void deleteFixedExpense(Long id) {
        FixedExpense fe = getOwned(id);
        fixedExpenseMapper.deleteById(id);
        log.info("固定支出删除: id={}, name={}", id, fe.getName());
    }

    private FixedExpense getOwned(Long id) {
        Long userId = UserContext.getUserId();
        FixedExpense fe = fixedExpenseMapper.selectById(id);
        if (fe == null) {
            throw new BusinessException(404, "固定支出不存在");
        }
        if (!fe.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权访问该固定支出");
        }
        return fe;
    }

    private FixedExpenseVO toVO(FixedExpense fe) {
        Category category = categoryMapper.selectById(fe.getCategoryId());
        return FixedExpenseVO.builder()
                .id(fe.getId())
                .amount(fe.getAmount())
                .categoryId(fe.getCategoryId())
                .categoryName(category != null ? category.getName() : "未分类")
                .categoryIcon(category != null ? category.getIcon() : "📦")
                .name(fe.getName())
                .dayOfMonth(fe.getDayOfMonth())
                .isActive(fe.getIsActive())
                .remark(fe.getRemark())
                .createdAt(fe.getCreatedAt())
                .build();
    }
}
```

- [ ] **Step 7: 创建 BillStatsService 接口**

```java
package com.youshu.bill.service;

import com.youshu.bill.model.dto.BillStatsVO;

/**
 * 统计服务接口
 */
public interface BillStatsService {

    /** 获取月统计 */
    BillStatsVO getMonthStats(String yearMonth);

    /** 获取周统计 */
    BillStatsVO getWeekStats(String dateStr);
}
```

- [ ] **Step 8: 创建 BillStatsServiceImpl.java**

```java
package com.youshu.bill.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.youshu.bill.entity.Bill;
import com.youshu.bill.entity.Category;
import com.youshu.bill.mapper.BillMapper;
import com.youshu.bill.mapper.CategoryMapper;
import com.youshu.bill.model.dto.BillStatsVO;
import com.youshu.bill.service.BillStatsService;
import com.youshu.security.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BillStatsServiceImpl implements BillStatsService {

    private final BillMapper billMapper;
    private final CategoryMapper categoryMapper;

    @Override
    public BillStatsVO getMonthStats(String yearMonth) {
        Long userId = UserContext.getUserId();
        LocalDate start = LocalDate.parse(yearMonth + "-01");
        LocalDate end = start.plusMonths(1);
        List<Bill> bills = queryBillsBetween(userId, start, end);

        return buildStats(bills, start, end);
    }

    @Override
    public BillStatsVO getWeekStats(String dateStr) {
        Long userId = UserContext.getUserId();
        LocalDate date = LocalDate.parse(dateStr);
        LocalDate monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate sunday = monday.plusDays(6);
        List<Bill> bills = queryBillsBetween(userId, monday, sunday.plusDays(1));

        return buildStats(bills, monday, sunday.plusDays(1));
    }

    private List<Bill> queryBillsBetween(Long userId, LocalDate start, LocalDate end) {
        return billMapper.selectList(
                new LambdaQueryWrapper<Bill>()
                        .eq(Bill::getUserId, userId)
                        .eq(Bill::getBillType, "EXPENSE")
                        .ge(Bill::getDate, start)
                        .lt(Bill::getDate, end)
                        .orderByAsc(Bill::getDate)
        );
    }

    private BillStatsVO buildStats(List<Bill> bills, LocalDate start, LocalDate end) {
        BigDecimal totalExpense = bills.stream()
                .map(Bill::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        int days = (int) (end.toEpochDay() - start.toEpochDay());
        BigDecimal avgDaily = days > 0
                ? totalExpense.divide(BigDecimal.valueOf(days), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        // 分类占比
        Map<Long, BigDecimal> categorySums = bills.stream()
                .collect(Collectors.groupingBy(
                        Bill::getCategoryId,
                        Collectors.reducing(BigDecimal.ZERO, Bill::getAmount, BigDecimal::add)
                ));

        List<BillStatsVO.CategoryBreakdown> breakdowns = new ArrayList<>();
        BigDecimal finalTotal = totalExpense;
        categorySums.forEach((catId, sum) -> {
            Category cat = categoryMapper.selectById(catId);
            double pct = finalTotal.compareTo(BigDecimal.ZERO) > 0
                    ? sum.multiply(BigDecimal.valueOf(100)).divide(finalTotal, 1, RoundingMode.HALF_UP).doubleValue()
                    : 0;
            breakdowns.add(BillStatsVO.CategoryBreakdown.builder()
                    .categoryId(catId)
                    .categoryName(cat != null ? cat.getName() : "未分类")
                    .icon(cat != null ? cat.getIcon() : "📦")
                    .color(cat != null ? cat.getColor() : "#95A5A6")
                    .amount(sum)
                    .percentage(pct)
                    .build());
        });

        // 每日趋势
        Map<LocalDate, BigDecimal> dailySums = bills.stream()
                .collect(Collectors.groupingBy(
                        Bill::getDate,
                        Collectors.reducing(BigDecimal.ZERO, Bill::getAmount, BigDecimal::add)
                ));

        List<BillStatsVO.DailyTrend> trends = new ArrayList<>();
        for (LocalDate d = start; d.isBefore(end) && d.isBefore(LocalDate.now().plusDays(1)); d = d.plusDays(1)) {
            BigDecimal amt = dailySums.getOrDefault(d, BigDecimal.ZERO);
            trends.add(BillStatsVO.DailyTrend.builder()
                    .date(d.toString())
                    .amount(amt)
                    .build());
        }

        return BillStatsVO.builder()
                .totalExpense(totalExpense)
                .totalCount(bills.size())
                .avgDaily(avgDaily)
                .categoryBreakdown(breakdowns)
                .dailyTrend(trends)
                .build();
    }
}
```

- [ ] **Step 9: 创建 BillTemplateService 接口**

```java
package com.youshu.bill.service;

import com.youshu.bill.model.dto.BillTemplateRequest;
import com.youshu.bill.model.dto.BillTemplateVO;

import java.util.List;

/**
 * 快速记账模板服务接口
 */
public interface BillTemplateService {

    /** 获取模板列表（手动模板 + 自动推荐融合） */
    List<BillTemplateVO> listTemplates();

    /** 保存为手动模板 */
    BillTemplateVO createTemplate(BillTemplateRequest request);

    /** 删除手动模板 */
    void deleteTemplate(Long id);
}
```

- [ ] **Step 10: 创建 BillTemplateServiceImpl.java**

```java
package com.youshu.bill.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.youshu.bill.entity.Bill;
import com.youshu.bill.entity.BillTemplate;
import com.youshu.bill.entity.Category;
import com.youshu.bill.mapper.BillMapper;
import com.youshu.bill.mapper.BillTemplateMapper;
import com.youshu.bill.mapper.CategoryMapper;
import com.youshu.bill.model.dto.BillTemplateRequest;
import com.youshu.bill.model.dto.BillTemplateVO;
import com.youshu.bill.service.BillTemplateService;
import com.youshu.common.exception.BusinessException;
import com.youshu.security.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class BillTemplateServiceImpl implements BillTemplateService {

    private final BillTemplateMapper billTemplateMapper;
    private final BillMapper billMapper;
    private final CategoryMapper categoryMapper;

    @Override
    public List<BillTemplateVO> listTemplates() {
        Long userId = UserContext.getUserId();
        List<BillTemplateVO> result = new ArrayList<>();

        // 1. 手动模板
        List<BillTemplate> manualTemplates = billTemplateMapper.selectList(
                new LambdaQueryWrapper<BillTemplate>()
                        .eq(BillTemplate::getUserId, userId)
                        .orderByAsc(BillTemplate::getSortOrder)
        );

        Set<String> seen = new HashSet<>();
        for (BillTemplate t : manualTemplates) {
            Category cat = categoryMapper.selectById(t.getCategoryId());
            result.add(BillTemplateVO.builder()
                    .id(t.getId())
                    .name(t.getName())
                    .amount(t.getAmount())
                    .categoryId(t.getCategoryId())
                    .categoryName(cat != null ? cat.getName() : "未分类")
                    .categoryIcon(cat != null ? cat.getIcon() : "📦")
                    .categoryColor(cat != null ? cat.getColor() : "#95A5A6")
                    .source("MANUAL")
                    .build());
            seen.add(t.getCategoryId() + ":" + t.getAmount().toString());
        }

        // 2. 自动推荐：最近 30 天高频 (amount, category_id) 组合 TOP 5
        LocalDate thirtyDaysAgo = LocalDate.now().minusDays(30);
        List<Bill> recentBills = billMapper.selectList(
                new LambdaQueryWrapper<Bill>()
                        .eq(Bill::getUserId, userId)
                        .eq(Bill::getBillType, "EXPENSE")
                        .ge(Bill::getDate, thirtyDaysAgo)
        );

        Map<String, Long> freqMap = recentBills.stream()
                .collect(Collectors.groupingBy(
                        b -> b.getCategoryId() + ":" + b.getAmount().toString(),
                        Collectors.counting()
                ));

        freqMap.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(5)
                .forEach(entry -> {
                    String key = entry.getKey();
                    if (seen.contains(key)) return;  // 与手动模板去重

                    String[] parts = key.split(":");
                    Long catId = Long.parseLong(parts[0]);
                    BigDecimal amt = new BigDecimal(parts[1]);

                    Category cat = categoryMapper.selectById(catId);
                    result.add(BillTemplateVO.builder()
                            .id(null)
                            .name(cat != null ? cat.getName() : "常用")
                            .amount(amt)
                            .categoryId(catId)
                            .categoryName(cat != null ? cat.getName() : "未分类")
                            .categoryIcon(cat != null ? cat.getIcon() : "📦")
                            .categoryColor(cat != null ? cat.getColor() : "#95A5A6")
                            .source("AUTO_RECOMMEND")
                            .build());
                });

        return result;
    }

    @Override
    @Transactional
    public BillTemplateVO createTemplate(BillTemplateRequest request) {
        Long userId = UserContext.getUserId();

        // 去重检查
        Long count = billTemplateMapper.selectCount(
                new LambdaQueryWrapper<BillTemplate>()
                        .eq(BillTemplate::getUserId, userId)
                        .eq(BillTemplate::getAmount, request.getAmount())
                        .eq(BillTemplate::getCategoryId, request.getCategoryId())
        );
        if (count > 0) {
            throw new BusinessException("该模板已存在");
        }

        BillTemplate t = new BillTemplate();
        t.setUserId(userId);
        t.setName(request.getName());
        t.setAmount(request.getAmount());
        t.setCategoryId(request.getCategoryId());
        t.setSortOrder(99);

        billTemplateMapper.insert(t);

        Category cat = categoryMapper.selectById(t.getCategoryId());
        return BillTemplateVO.builder()
                .id(t.getId())
                .name(t.getName())
                .amount(t.getAmount())
                .categoryId(t.getCategoryId())
                .categoryName(cat != null ? cat.getName() : "未分类")
                .categoryIcon(cat != null ? cat.getIcon() : "📦")
                .categoryColor(cat != null ? cat.getColor() : "#95A5A6")
                .source("MANUAL")
                .build();
    }

    @Override
    @Transactional
    public void deleteTemplate(Long id) {
        BillTemplate t = billTemplateMapper.selectById(id);
        if (t == null) {
            throw new BusinessException(404, "模板不存在");
        }
        Long userId = UserContext.getUserId();
        if (!t.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权操作此模板");
        }
        billTemplateMapper.deleteById(id);
    }
}
```

- [ ] **Step 11: Commit**

```bash
git add backend/youshu-bill/src/main/java/com/youshu/bill/service/
git commit -m "feat(bill): add BillService, CategoryService, FixedExpenseService, BillStatsService, BillTemplateService"
```

---

### Task 6: Controller — 4 个 Controller

**Files:**
- Create: `backend/youshu-bill/src/main/java/com/youshu/bill/controller/BillController.java`
- Create: `backend/youshu-bill/src/main/java/com/youshu/bill/controller/CategoryController.java`
- Create: `backend/youshu-bill/src/main/java/com/youshu/bill/controller/FixedExpenseController.java`
- Create: `backend/youshu-bill/src/main/java/com/youshu/bill/controller/BillTemplateController.java`
- Modify: `backend/youshu-bill/pom.xml`

**Interfaces:**
- Consumes: Service 接口 (Task 5)
- Produces: REST API 端点供前端调用

- [ ] **Step 1: 为 youshu-bill/pom.xml 添加 Knife4j 依赖**

在 `backend/youshu-bill/pom.xml` 的 `<dependencies>` 内末尾（`</dependencies>` 前）添加：

```xml
        <dependency>
            <groupId>com.github.xiaoymin</groupId>
            <artifactId>knife4j-openapi3-jakarta-spring-boot-starter</artifactId>
        </dependency>
```

- [ ] **Step 2: 创建 BillController.java**

```java
package com.youshu.bill.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.youshu.bill.model.dto.BillRequest;
import com.youshu.bill.model.dto.BillStatsVO;
import com.youshu.bill.model.dto.BillVO;
import com.youshu.bill.service.BillService;
import com.youshu.bill.service.BillStatsService;
import com.youshu.common.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "账单", description = "账单 CRUD、统计")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class BillController {

    private final BillService billService;
    private final BillStatsService billStatsService;

    @Operation(summary = "账单列表（分页，按月/分类筛选）")
    @GetMapping("/bills")
    public Result<Page<BillVO>> list(
            @RequestParam(required = false) String month,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        Page<BillVO> result = billService.listBills(month, categoryId, page, pageSize);
        return Result.ok(result);
    }

    @Operation(summary = "记一笔")
    @PostMapping("/bills")
    public Result<BillVO> create(@Valid @RequestBody BillRequest request) {
        BillVO vo = billService.createBill(request);
        return Result.ok(vo, "记账成功");
    }

    @Operation(summary = "更新账单")
    @PutMapping("/bills/{id}")
    public Result<BillVO> update(@PathVariable Long id, @Valid @RequestBody BillRequest request) {
        BillVO vo = billService.updateBill(id, request);
        return Result.ok(vo, "账单更新成功");
    }

    @Operation(summary = "删除账单")
    @DeleteMapping("/bills/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        billService.deleteBill(id);
        return Result.ok(null, "账单删除成功");
    }

    @Operation(summary = "月/周统计")
    @GetMapping("/bills/stats")
    public Result<BillStatsVO> stats(
            @RequestParam(defaultValue = "month") String type,
            @RequestParam String date) {
        BillStatsVO vo;
        if ("week".equals(type)) {
            vo = billStatsService.getWeekStats(date);
        } else {
            vo = billStatsService.getMonthStats(date);
        }
        return Result.ok(vo);
    }
}
```

- [ ] **Step 3: 创建 CategoryController.java**

```java
package com.youshu.bill.controller;

import com.youshu.bill.model.dto.CategoryRequest;
import com.youshu.bill.model.dto.CategoryVO;
import com.youshu.bill.service.CategoryService;
import com.youshu.common.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "分类", description = "账单分类管理")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    @Operation(summary = "分类列表")
    @GetMapping("/categories")
    public Result<List<CategoryVO>> list() {
        return Result.ok(categoryService.listCategories());
    }

    @Operation(summary = "新增自定义分类")
    @PostMapping("/categories")
    public Result<CategoryVO> create(@Valid @RequestBody CategoryRequest request) {
        return Result.ok(categoryService.createCategory(request), "分类创建成功");
    }

    @Operation(summary = "更新分类")
    @PutMapping("/categories/{id}")
    public Result<CategoryVO> update(@PathVariable Long id, @Valid @RequestBody CategoryRequest request) {
        return Result.ok(categoryService.updateCategory(id, request), "分类更新成功");
    }

    @Operation(summary = "删除分类")
    @DeleteMapping("/categories/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        categoryService.deleteCategory(id);
        return Result.ok(null, "分类删除成功");
    }
}
```

- [ ] **Step 4: 创建 FixedExpenseController.java**

```java
package com.youshu.bill.controller;

import com.youshu.bill.model.dto.FixedExpenseRequest;
import com.youshu.bill.model.dto.FixedExpenseVO;
import com.youshu.bill.service.FixedExpenseService;
import com.youshu.common.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "固定支出", description = "固定支出管理、自动生成")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class FixedExpenseController {

    private final FixedExpenseService fixedExpenseService;

    @Operation(summary = "固定支出列表")
    @GetMapping("/fixed-expenses")
    public Result<List<FixedExpenseVO>> list() {
        return Result.ok(fixedExpenseService.listFixedExpenses());
    }

    @Operation(summary = "创建固定支出")
    @PostMapping("/fixed-expenses")
    public Result<FixedExpenseVO> create(@Valid @RequestBody FixedExpenseRequest request) {
        return Result.ok(fixedExpenseService.createFixedExpense(request), "固定支出创建成功");
    }

    @Operation(summary = "更新固定支出")
    @PutMapping("/fixed-expenses/{id}")
    public Result<FixedExpenseVO> update(@PathVariable Long id, @Valid @RequestBody FixedExpenseRequest request) {
        return Result.ok(fixedExpenseService.updateFixedExpense(id, request), "固定支出更新成功");
    }

    @Operation(summary = "启用/暂停固定支出")
    @PatchMapping("/fixed-expenses/{id}/toggle")
    public Result<FixedExpenseVO> toggle(@PathVariable Long id) {
        return Result.ok(fixedExpenseService.toggleFixedExpense(id));
    }

    @Operation(summary = "删除固定支出")
    @DeleteMapping("/fixed-expenses/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        fixedExpenseService.deleteFixedExpense(id);
        return Result.ok(null, "固定支出删除成功");
    }
}
```

- [ ] **Step 5: 创建 BillTemplateController.java**

```java
package com.youshu.bill.controller;

import com.youshu.bill.model.dto.BillTemplateRequest;
import com.youshu.bill.model.dto.BillTemplateVO;
import com.youshu.bill.service.BillTemplateService;
import com.youshu.common.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "快速记账模板", description = "模板管理 + 自动推荐")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class BillTemplateController {

    private final BillTemplateService billTemplateService;

    @Operation(summary = "模板列表（手动模板 + 自动推荐）")
    @GetMapping("/bill-templates")
    public Result<List<BillTemplateVO>> list() {
        return Result.ok(billTemplateService.listTemplates());
    }

    @Operation(summary = "保存为模板")
    @PostMapping("/bill-templates")
    public Result<BillTemplateVO> create(@Valid @RequestBody BillTemplateRequest request) {
        return Result.ok(billTemplateService.createTemplate(request), "模板保存成功");
    }

    @Operation(summary = "删除模板")
    @DeleteMapping("/bill-templates/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        billTemplateService.deleteTemplate(id);
        return Result.ok(null, "模板删除成功");
    }
}
```

- [ ] **Step 6: Commit**

```bash
git add backend/youshu-bill/src/main/java/com/youshu/bill/controller/ backend/youshu-bill/pom.xml
git commit -m "feat(bill): add BillController, CategoryController, FixedExpenseController, BillTemplateController"
```

---

### Task 7: Scheduler — 固定支出定时任务 + 登录兜底

**Files:**
- Create: `backend/youshu-bill/src/main/java/com/youshu/bill/scheduler/FixedExpenseScheduler.java`
- Create: `backend/youshu-bill/src/main/java/com/youshu/bill/scheduler/FixedExpenseLoginTrigger.java`

**Interfaces:**
- Consumes: `FixedExpenseMapper`, `BillMapper` (Task 3)
- Produces: 自动生成的 Bill 记录

- [ ] **Step 0: 在 YoushuApplication 上启用 @EnableAsync**

在 `backend/youshu-web/src/main/java/com/youshu/YoushuApplication.java` 的类注解上添加 `@EnableAsync`：

```java
@SpringBootApplication
@MapperScan("com.youshu.**.mapper")
@EnableScheduling
@EnableAsync
public class YoushuApplication {
```

- [ ] **Step 1: 创建 FixedExpenseScheduler.java**

```java
package com.youshu.bill.scheduler;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.youshu.bill.entity.Bill;
import com.youshu.bill.entity.FixedExpense;
import com.youshu.bill.mapper.BillMapper;
import com.youshu.bill.mapper.FixedExpenseMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 固定支出定时生成 — 每天 00:10 执行
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FixedExpenseScheduler {

    private final FixedExpenseMapper fixedExpenseMapper;
    private final BillMapper billMapper;

    @Scheduled(cron = "0 10 0 * * ?")
    public void generateFixedBills() {
        log.info("固定支出定时任务开始");

        // 查询所有启用的固定支出，其 day_of_month 匹配今天
        int today = LocalDate.now().getDayOfMonth();
        var list = fixedExpenseMapper.selectList(
                new LambdaQueryWrapper<FixedExpense>()
                        .eq(FixedExpense::getIsActive, true)
                        .eq(FixedExpense::getDayOfMonth, today)
        );

        int generated = 0;
        for (FixedExpense fe : list) {
            // 去重检查
            Long exists = billMapper.selectCount(
                    new LambdaQueryWrapper<Bill>()
                            .eq(Bill::getUserId, fe.getUserId())
                            .eq(Bill::getFixedExpenseId, fe.getId())
                            .eq(Bill::getDate, LocalDate.now())
            );

            if (exists == 0) {
                Bill bill = new Bill();
                bill.setUserId(fe.getUserId());
                bill.setAmount(fe.getAmount());
                bill.setCategoryId(fe.getCategoryId());
                bill.setDate(LocalDate.now());
                bill.setRemark(fe.getRemark());
                bill.setBillType("EXPENSE");
                bill.setSource("AUTO");
                bill.setFixedExpenseId(fe.getId());
                bill.setCreatedAt(LocalDateTime.now());

                billMapper.insert(bill);
                generated++;
            }
        }

        log.info("固定支出定时任务完成，生成 {} 条账单", generated);
    }
}
```

- [ ] **Step 2: 创建 FixedExpenseLoginTrigger.java**

```java
package com.youshu.bill.scheduler;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.youshu.bill.entity.Bill;
import com.youshu.bill.entity.FixedExpense;
import com.youshu.bill.mapper.BillMapper;
import com.youshu.bill.mapper.FixedExpenseMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 登录兜底 — 补生成本月遗漏的固定支出账单
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FixedExpenseLoginTrigger {

    private final FixedExpenseMapper fixedExpenseMapper;
    private final BillMapper billMapper;

    @Async
    @EventListener
    public void onLogin(AuthenticationSuccessEvent event) {
        Authentication auth = event.getAuthentication();
        Long userId = Long.parseLong(auth.getPrincipal().toString());

        // 检查本月是否有 AUTO 来源账单
        LocalDate monthStart = LocalDate.now().withDayOfMonth(1);
        Long autoCount = billMapper.selectCount(
                new LambdaQueryWrapper<Bill>()
                        .eq(Bill::getUserId, userId)
                        .eq(Bill::getSource, "AUTO")
                        .ge(Bill::getDate, monthStart)
        );

        if (autoCount > 0) {
            return; // 本月已有，跳过
        }

        // 补生成本月应有的固定支出账单
        var activeExpenses = fixedExpenseMapper.selectList(
                new LambdaQueryWrapper<FixedExpense>()
                        .eq(FixedExpense::getUserId, userId)
                        .eq(FixedExpense::getIsActive, true)
        );

        int generated = 0;
        int today = LocalDate.now().getDayOfMonth();

        for (FixedExpense fe : activeExpenses) {
            // 只生成 day_of_month <= 今天的（已过去的生成日）
            if (fe.getDayOfMonth() > today) continue;

            LocalDate genDate = LocalDate.now().withDayOfMonth(Math.min(fe.getDayOfMonth(), LocalDate.now().lengthOfMonth()));

            // 去重
            Long exists = billMapper.selectCount(
                    new LambdaQueryWrapper<Bill>()
                            .eq(Bill::getUserId, userId)
                            .eq(Bill::getFixedExpenseId, fe.getId())
                            .eq(Bill::getDate, genDate)
            );

            if (exists == 0) {
                Bill bill = new Bill();
                bill.setUserId(userId);
                bill.setAmount(fe.getAmount());
                bill.setCategoryId(fe.getCategoryId());
                bill.setDate(genDate);
                bill.setRemark(fe.getRemark());
                bill.setBillType("EXPENSE");
                bill.setSource("AUTO");
                bill.setFixedExpenseId(fe.getId());
                bill.setCreatedAt(LocalDateTime.now());

                billMapper.insert(bill);
                generated++;
            }
        }

        if (generated > 0) {
            log.info("登录兜底补生成固定支出: userId={}, count={}", userId, generated);
        }
    }
}
```

- [ ] **Step 3: Commit**

```bash
git add backend/youshu-bill/src/main/java/com/youshu/bill/scheduler/
git commit -m "feat(bill): add FixedExpenseScheduler + LoginTrigger for auto bill generation"
```

---

### Task 8: 编译验证 + 更新测试基础设施

**Files:**
- Modify: `backend/youshu-web/src/test/java/com/youshu/BaseIntegrationTest.java`

**Interfaces:**
- Produces: 测试环境支持 bill 相关表

- [ ] **Step 1: 更新 BaseIntegrationTest 清理 bill 相关表 + 种子分类数据**

在 `BaseIntegrationTest.java` 的 `setUp()` 方法中，找到 `jdbcTemplate.execute("DELETE FROM sub_task");` 这行，在它**前面**添加：

```java
        // 清理账单相关表（注意外键依赖顺序：先子表后父表）
        jdbcTemplate.execute("DELETE FROM `bill_template`");
        jdbcTemplate.execute("DELETE FROM `bill`");
        jdbcTemplate.execute("DELETE FROM `fixed_expense`");
        jdbcTemplate.execute("DELETE FROM `category` WHERE user_id IS NOT NULL");
```

并在 `ALTER TABLE ... RESTART WITH` 区域（`period_setting` 之后）添加：

```java
        jdbcTemplate.execute("ALTER TABLE `bill` ALTER COLUMN id RESTART WITH 1");
        jdbcTemplate.execute("ALTER TABLE `fixed_expense` ALTER COLUMN id RESTART WITH 1");
        jdbcTemplate.execute("ALTER TABLE `category` ALTER COLUMN id RESTART WITH 7");  // 保留预设 1-6
        jdbcTemplate.execute("ALTER TABLE `bill_template` ALTER COLUMN id RESTART WITH 1");
```

并在创建测试用户后、创建测试邀请码前，添加种子分类数据（H2 不执行 V1 Flyway 的 INSERT）：

```java
        // 插入系统预设分类（与 V1 Flyway 一致，测试环境 H2 需要手动插入）
        jdbcTemplate.update("INSERT INTO `category` (user_id, name, icon, color, sort_order, is_system) VALUES (NULL, '餐饮', '🍜', '#E74C3C', 1, TRUE)");
        jdbcTemplate.update("INSERT INTO `category` (user_id, name, icon, color, sort_order, is_system) VALUES (NULL, '交通', '🚌', '#3498DB', 2, TRUE)");
        jdbcTemplate.update("INSERT INTO `category` (user_id, name, icon, color, sort_order, is_system) VALUES (NULL, '购物', '🛒', '#E91E63', 3, TRUE)");
        jdbcTemplate.update("INSERT INTO `category` (user_id, name, icon, color, sort_order, is_system) VALUES (NULL, '娱乐', '🎮', '#9B59B6', 4, TRUE)");
        jdbcTemplate.update("INSERT INTO `category` (user_id, name, icon, color, sort_order, is_system) VALUES (NULL, '学习', '📚', '#2ECC71', 5, TRUE)");
        jdbcTemplate.update("INSERT INTO `category` (user_id, name, icon, color, sort_order, is_system) VALUES (NULL, '其他', '📦', '#95A5A6', 6, TRUE)");
```

- [ ] **Step 2: 编译 + 安装到本地仓库**

```bash
cd backend && mvn install -DskipTests
```

预期：BUILD SUCCESS，所有模块编译通过。

- [ ] **Step 3: Commit**

```bash
git add backend/youshu-web/src/test/java/com/youshu/BaseIntegrationTest.java
git commit -m "test(bill): add bill table cleanup + category seed data to BaseIntegrationTest"
```

---

### Task 9: 集成测试 — BillControllerTest

**Files:**
- Create: `backend/youshu-web/src/test/java/com/youshu/BillControllerTest.java`

**Interfaces:**
- Consumes: API 端点 (Task 6), BaseIntegrationTest

- [ ] **Step 1: 创建 BillControllerTest.java**

```java
package com.youshu;

import com.youshu.bill.model.dto.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("BillController 集成测试")
class BillControllerTest extends BaseIntegrationTest {

    // ============ 账单 CRUD ============

    @Nested
    @DisplayName("POST /api/v1/bills — 记一笔")
    class CreateBill {

        @Test
        @DisplayName("正常创建 → 返回 BillVO")
        void shouldCreateBill() throws Exception {
            BillRequest request = new BillRequest();
            request.setAmount(new BigDecimal("35.50"));
            request.setCategoryId(1L);  // 餐饮
            request.setDate(LocalDate.now());
            request.setRemark("午餐");

            mockMvc.perform(post("/api/v1/bills")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.amount").value(35.50))
                    .andExpect(jsonPath("$.data.categoryName").value("餐饮"))
                    .andExpect(jsonPath("$.data.source").value("MANUAL"));
        }

        @Test
        @DisplayName("金额为空 → 校验失败 400")
        void shouldFailWithNullAmount() throws Exception {
            BillRequest request = new BillRequest();
            request.setCategoryId(1L);

            mockMvc.perform(post("/api/v1/bills")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("金额为 0 → 校验失败")
        void shouldFailWithZeroAmount() throws Exception {
            BillRequest request = new BillRequest();
            request.setAmount(BigDecimal.ZERO);
            request.setCategoryId(1L);

            mockMvc.perform(post("/api/v1/bills")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("未设置日期 → 默认使用当天")
        void shouldDefaultToToday() throws Exception {
            BillRequest request = new BillRequest();
            request.setAmount(new BigDecimal("20.00"));
            request.setCategoryId(1L);

            mockMvc.perform(post("/api/v1/bills")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.date").value(LocalDate.now().toString()));
        }
    }

    @Nested
    @DisplayName("GET /api/v1/bills — 账单列表")
    class ListBills {

        @Test
        @DisplayName("按月筛选 → 返回当月账单")
        void shouldFilterByMonth() throws Exception {
            // 创建一条本月账单
            BillRequest request = new BillRequest();
            request.setAmount(new BigDecimal("50.00"));
            request.setCategoryId(1L);
            request.setDate(LocalDate.now());

            mockMvc.perform(post("/api/v1/bills")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk());

            String month = LocalDate.now().toString().substring(0, 7);
            mockMvc.perform(get("/api/v1/bills")
                            .header("Authorization", "Bearer " + userToken)
                            .param("month", month))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.records.length()").value(1));
        }

        @Test
        @DisplayName("数据隔离 → 用户A不能看到用户B的账单")
        void shouldIsolateByUser() throws Exception {
            BillRequest request = new BillRequest();
            request.setAmount(new BigDecimal("100.00"));
            request.setCategoryId(1L);
            request.setDate(LocalDate.now());

            mockMvc.perform(post("/api/v1/bills")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk());

            // admin 看不到 user 的账单
            String month = LocalDate.now().toString().substring(0, 7);
            mockMvc.perform(get("/api/v1/bills")
                            .header("Authorization", "Bearer " + adminToken)
                            .param("month", month))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.records.length()").value(0));
        }
    }

    @Nested
    @DisplayName("PUT /api/v1/bills/{id} — 更新账单")
    class UpdateBill {

        @Test
        @DisplayName("正常更新 → 返回更新后的 BillVO")
        void shouldUpdateBill() throws Exception {
            BillRequest createReq = new BillRequest();
            createReq.setAmount(new BigDecimal("30.00"));
            createReq.setCategoryId(1L);
            createReq.setDate(LocalDate.now());

            String resp = mockMvc.perform(post("/api/v1/bills")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(createReq)))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            String billId = objectMapper.readTree(resp).get("data").get("id").asText();

            BillRequest updateReq = new BillRequest();
            updateReq.setAmount(new BigDecimal("50.00"));
            updateReq.setCategoryId(2L);
            updateReq.setDate(LocalDate.now());
            updateReq.setRemark("更新后的备注");

            mockMvc.perform(put("/api/v1/bills/" + billId)
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(updateReq)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.amount").value(50.00))
                    .andExpect(jsonPath("$.data.remark").value("更新后的备注"));
        }
    }

    @Nested
    @DisplayName("DELETE /api/v1/bills/{id} — 删除账单")
    class DeleteBill {

        @Test
        @DisplayName("正常删除 → 成功")
        void shouldDeleteBill() throws Exception {
            BillRequest request = new BillRequest();
            request.setAmount(new BigDecimal("10.00"));
            request.setCategoryId(1L);

            String resp = mockMvc.perform(post("/api/v1/bills")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            String billId = objectMapper.readTree(resp).get("data").get("id").asText();

            mockMvc.perform(delete("/api/v1/bills/" + billId)
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));
        }
    }

    // ============ 统计 ============

    @Nested
    @DisplayName("GET /api/v1/bills/stats — 统计")
    class Stats {

        @Test
        @DisplayName("月统计 → 返回总支出 + 分类占比 + 趋势")
        void shouldReturnMonthStats() throws Exception {
            String month = LocalDate.now().toString().substring(0, 7);
            mockMvc.perform(get("/api/v1/bills/stats")
                            .header("Authorization", "Bearer " + userToken)
                            .param("type", "month")
                            .param("date", month))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.totalExpense").isNumber())
                    .andExpect(jsonPath("$.data.totalCount").isNumber());
        }

        @Test
        @DisplayName("周统计 → 返回本周数据")
        void shouldReturnWeekStats() throws Exception {
            mockMvc.perform(get("/api/v1/bills/stats")
                            .header("Authorization", "Bearer " + userToken)
                            .param("type", "week")
                            .param("date", LocalDate.now().toString()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));
        }
    }

    // ============ 分类 ============

    @Nested
    @DisplayName("分类管理")
    class Category {

        @Test
        @DisplayName("分类列表 → 包含 6 个系统预设")
        void shouldListCategories() throws Exception {
            mockMvc.perform(get("/api/v1/categories")
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.length()").value(6));
        }

        @Test
        @DisplayName("新增自定义分类 → 成功")
        void shouldCreateCategory() throws Exception {
            CategoryRequest request = new CategoryRequest();
            request.setName("健身");
            request.setIcon("💪");
            request.setColor("#27AE60");

            mockMvc.perform(post("/api/v1/categories")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.name").value("健身"))
                    .andExpect(jsonPath("$.data.isSystem").value(false));
        }

        @Test
        @DisplayName("删除系统预设 → 应拒绝")
        void shouldFailDeleteSystemCategory() throws Exception {
            mockMvc.perform(delete("/api/v1/categories/1")
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400));
        }
    }

    // ============ 固定支出 ============

    @Nested
    @DisplayName("固定支出管理")
    class FixedExpense {

        @Test
        @DisplayName("创建固定支出 → 成功")
        void shouldCreateFixedExpense() throws Exception {
            FixedExpenseRequest request = new FixedExpenseRequest();
            request.setAmount(new BigDecimal("29.00"));
            request.setCategoryId(1L);
            request.setName("话费");
            request.setDayOfMonth(1);

            mockMvc.perform(post("/api/v1/fixed-expenses")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.name").value("话费"))
                    .andExpect(jsonPath("$.data.isActive").value(true));
        }

        @Test
        @DisplayName("暂停/启用固定支出 → 状态切换")
        void shouldToggleFixedExpense() throws Exception {
            FixedExpenseRequest request = new FixedExpenseRequest();
            request.setAmount(new BigDecimal("29.00"));
            request.setCategoryId(1L);
            request.setName("话费");
            request.setDayOfMonth(1);

            String resp = mockMvc.perform(post("/api/v1/fixed-expenses")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            String id = objectMapper.readTree(resp).get("data").get("id").asText();

            mockMvc.perform(patch("/api/v1/fixed-expenses/" + id + "/toggle")
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.isActive").value(false));
        }

        @Test
        @DisplayName("日期不在 1-28 范围 → 校验失败")
        void shouldFailInvalidDayOfMonth() throws Exception {
            FixedExpenseRequest request = new FixedExpenseRequest();
            request.setAmount(new BigDecimal("10.00"));
            request.setCategoryId(1L);
            request.setName("测试");
            request.setDayOfMonth(31);

            mockMvc.perform(post("/api/v1/fixed-expenses")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }
    }

    // ============ 快速记账模板 ============

    @Nested
    @DisplayName("快速记账模板")
    class BillTemplate {

        @Test
        @DisplayName("模板列表 → 含自动推荐")
        void shouldListTemplates() throws Exception {
            mockMvc.perform(get("/api/v1/bill-templates")
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));
        }

        @Test
        @DisplayName("保存模板 → 成功")
        void shouldCreateTemplate() throws Exception {
            BillTemplateRequest request = new BillTemplateRequest();
            request.setName("午餐");
            request.setAmount(new BigDecimal("30.00"));
            request.setCategoryId(1L);

            mockMvc.perform(post("/api/v1/bill-templates")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.name").value("午餐"))
                    .andExpect(jsonPath("$.data.source").value("MANUAL"));
        }
    }
}
```

- [ ] **Step 2: 运行测试**

```bash
cd backend && mvn test -pl youshu-web -Dtest="BillControllerTest"
```

预期：全部 18 个测试通过。

- [ ] **Step 3: 运行全部已有测试确保不回归**

```bash
cd backend && mvn test -pl youshu-web
```

- [ ] **Step 4: Commit**

```bash
git add backend/youshu-web/src/test/java/com/youshu/BillControllerTest.java
git commit -m "test(bill): add BillControllerTest (18 test cases)"
```

---

### Task 10: 前端 API 层 — 重写 bill.js

**Files:**
- Modify: `frontend/src/api/bill.js`

**Interfaces:**
- Produces: API 函数供 Store (Task 11) 调用

- [ ] **Step 1: 重写 bill.js**

```js
import http from './index'

// ===== 账单 =====
export function getBills(params) {
  return http.get('/bills', { params })
}

export function createBill(data) {
  return http.post('/bills', data)
}

export function updateBill(id, data) {
  return http.put(`/bills/${id}`, data)
}

export function deleteBill(id) {
  return http.delete(`/bills/${id}`)
}

export function getBillStats(params) {
  return http.get('/bills/stats', { params })
}

// ===== 分类 =====
export function getCategories() {
  return http.get('/categories')
}

export function createCategory(data) {
  return http.post('/categories', data)
}

export function updateCategory(id, data) {
  return http.put(`/categories/${id}`, data)
}

export function deleteCategory(id) {
  return http.delete(`/categories/${id}`)
}

// ===== 固定支出 =====
export function getFixedExpenses() {
  return http.get('/fixed-expenses')
}

export function createFixedExpense(data) {
  return http.post('/fixed-expenses', data)
}

export function updateFixedExpense(id, data) {
  return http.put(`/fixed-expenses/${id}`, data)
}

export function toggleFixedExpense(id) {
  return http.patch(`/fixed-expenses/${id}/toggle`)
}

export function deleteFixedExpense(id) {
  return http.delete(`/fixed-expenses/${id}`)
}

// ===== 快速记账模板 =====
export function getBillTemplates() {
  return http.get('/bill-templates')
}

export function createBillTemplate(data) {
  return http.post('/bill-templates', data)
}

export function deleteBillTemplate(id) {
  return http.delete(`/bill-templates/${id}`)
}
```

- [ ] **Step 2: Commit**

```bash
git add frontend/src/api/bill.js
git commit -m "feat(bill): rewrite frontend bill API layer (17 endpoints)"
```

---

### Task 11: 前端 Pinia Store — stores/bill.js

**Files:**
- Create: `frontend/src/stores/bill.js`

**Interfaces:**
- Produces: `useBillStore` 供组件 (Task 12-15) 使用

- [ ] **Step 1: 创建 bill store**

```js
import { defineStore } from 'pinia'
import {
  getBills, createBill, updateBill, deleteBill, getBillStats,
  getCategories, createCategory, updateCategory, deleteCategory,
  getFixedExpenses, createFixedExpense, updateFixedExpense,
  toggleFixedExpense, deleteFixedExpense,
  getBillTemplates, createBillTemplate, deleteBillTemplate
} from '@/api/bill'
import { ElMessage } from 'element-plus'

export const useBillStore = defineStore('bill', {
  state: () => ({
    currentView: 'month',
    currentDate: new Date().toISOString().slice(0, 7),
    bills: [],
    billTotal: 0,
    billPage: 1,
    billPageSize: 20,
    stats: null,
    categories: [],
    fixedExpenses: [],
    templates: [],
    loading: false
  }),

  getters: {
    /** 按日期分组账单 */
    groupedBills(state) {
      const groups = {}
      for (const bill of state.bills) {
        const key = bill.date
        if (!groups[key]) groups[key] = []
        groups[key].push(bill)
      }
      // 按日期降序排列
      return Object.entries(groups).sort((a, b) => b[0].localeCompare(a[0]))
    },

    /** 当天日期标签 */
    dateLabel() {
      return (dateStr) => {
        const today = new Date().toISOString().slice(0, 10)
        const yesterday = new Date(Date.now() - 86400000).toISOString().slice(0, 10)
        if (dateStr === today) return '今天'
        if (dateStr === yesterday) return '昨天'
        return dateStr
      }
    }
  },

  actions: {
    async fetchBills(params = {}) {
      this.loading = true
      try {
        const res = await getBills({
          month: this.currentView === 'month' ? this.currentDate : undefined,
          ...params,
          page: this.billPage,
          pageSize: this.billPageSize
        })
        this.bills = res.data.records || []
        this.billTotal = res.data.total || 0
      } finally {
        this.loading = false
      }
    },

    async fetchStats(params = {}) {
      try {
        const res = await getBillStats({
          type: this.currentView,
          date: this.currentDate,
          ...params
        })
        this.stats = res.data
      } catch (e) {
        this.stats = null
      }
    },

    async createBill(data) {
      await createBill(data)
      ElMessage.success('记账成功')
      await this.fetchBills()
      await this.fetchStats()
      await this.fetchTemplates()
    },

    async updateBill(id, data) {
      await updateBill(id, data)
      ElMessage.success('账单更新成功')
      await this.fetchBills()
      await this.fetchStats()
    },

    async deleteBill(id) {
      await deleteBill(id)
      ElMessage.success('账单已删除')
      await this.fetchBills()
      await this.fetchStats()
    },

    // ===== 分类 =====
    async fetchCategories() {
      const res = await getCategories()
      this.categories = res.data || []
    },

    async createCategory(data) {
      await createCategory(data)
      ElMessage.success('分类创建成功')
      await this.fetchCategories()
    },

    async updateCategory(id, data) {
      await updateCategory(id, data)
      ElMessage.success('分类更新成功')
      await this.fetchCategories()
    },

    async deleteCategory(id) {
      await deleteCategory(id)
      ElMessage.success('分类已删除')
      await this.fetchCategories()
    },

    // ===== 固定支出 =====
    async fetchFixedExpenses() {
      const res = await getFixedExpenses()
      this.fixedExpenses = res.data || []
    },

    async createFixedExpense(data) {
      await createFixedExpense(data)
      ElMessage.success('固定支出创建成功')
      await this.fetchFixedExpenses()
    },

    async updateFixedExpense(id, data) {
      await updateFixedExpense(id, data)
      ElMessage.success('固定支出更新成功')
      await this.fetchFixedExpenses()
    },

    async toggleFixedExpense(id) {
      await toggleFixedExpense(id)
      await this.fetchFixedExpenses()
    },

    async deleteFixedExpense(id) {
      await deleteFixedExpense(id)
      ElMessage.success('固定支出已删除')
      await this.fetchFixedExpenses()
    },

    // ===== 快速记账模板 =====
    async fetchTemplates() {
      const res = await getBillTemplates()
      this.templates = res.data || []
    },

    async createTemplate(data) {
      await createBillTemplate(data)
      ElMessage.success('模板保存成功')
      await this.fetchTemplates()
    },

    async deleteTemplate(id) {
      await deleteBillTemplate(id)
      await this.fetchTemplates()
    },

    setView(view) {
      this.currentView = view
    },

    setDate(date) {
      this.currentDate = date
      this.billPage = 1
    }
  }
})
```

- [ ] **Step 2: Commit**

```bash
git add frontend/src/stores/bill.js
git commit -m "feat(bill): add Pinia bill store"
```

---

### Task 12: 前端组件 — BillStatsPanel.vue

**Files:**
- Create: `frontend/src/components/bill/BillStatsPanel.vue`
- Create: `frontend/src/composables/useBillStats.js`

**Interfaces:**
- Consumes: `useBillStore` (Task 11)
- Produces: 统计面板展示

- [ ] **Step 1: 创建 composables/useBillStats.js**

```js
import { computed } from 'vue'
import { useBillStore } from '@/stores/bill'

/**
 * ECharts 图表配置 Composable
 */
export function useBillStats() {
  const store = useBillStore()

  /** 分类饼图配置 */
  const pieOption = computed(() => {
    if (!store.stats?.categoryBreakdown) return {}
    return {
      tooltip: { trigger: 'item' },
      series: [{
        type: 'pie',
        radius: ['50%', '75%'],
        center: ['50%', '55%'],
        label: { show: false },
        data: store.stats.categoryBreakdown.map(item => ({
          name: item.categoryName,
          value: Number(item.amount)
        })),
        itemStyle: {
          color: (params) => store.stats.categoryBreakdown[params.dataIndex]?.color || '#95A5A6'
        }
      }]
    }
  })

  /** 每日趋势折线图配置 */
  const trendOption = computed(() => {
    if (!store.stats?.dailyTrend) return {}
    return {
      tooltip: { trigger: 'axis' },
      grid: { left: 40, right: 16, top: 20, bottom: 24 },
      xAxis: {
        type: 'category',
        data: store.stats.dailyTrend.map(d => d.date.slice(8)),
        axisLabel: { fontSize: 11 }
      },
      yAxis: {
        type: 'value',
        minInterval: 1,
        axisLabel: { fontSize: 11, formatter: '¥{value}' }
      },
      series: [{
        type: 'line',
        data: store.stats.dailyTrend.map(d => Number(d.amount)),
        smooth: true,
        lineStyle: { color: '#4A90D9', width: 2 },
        areaStyle: { color: 'rgba(74, 144, 217, 0.1)' },
        itemStyle: { color: '#4A90D9' }
      }]
    }
  })

  return { pieOption, trendOption }
}
```

- [ ] **Step 2: 创建 BillStatsPanel.vue**

```vue
<script setup>
import { useBillStore } from '@/stores/bill'
import { useBillStats } from '@/composables/useBillStats'
import VChart from 'vue-echarts'
import { use } from 'echarts/core'
import { PieChart, LineChart } from 'echarts/charts'
import { TooltipComponent, GridComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'

use([PieChart, LineChart, TooltipComponent, GridComponent, CanvasRenderer])

const store = useBillStore()
const { pieOption, trendOption } = useBillStats()
</script>

<template>
  <div class="stats-panel grid grid-cols-1 md:grid-cols-3 gap-4 mb-6">
    <!-- 总支出 -->
    <el-card shadow="hover" class="stat-card">
      <div class="text-center py-2">
        <p class="text-sm text-gray-500 mb-1">
          {{ store.currentView === 'month' ? '本月总支出' : '本周总支出' }}
        </p>
        <p class="text-3xl font-bold text-red-500">
          ¥{{ store.stats?.totalExpense?.toFixed(2) || '0.00' }}
        </p>
        <p class="text-xs text-gray-400 mt-1">
          {{ store.stats?.totalCount || 0 }} 笔 · 日均 ¥{{ store.stats?.avgDaily?.toFixed(2) || '0.00' }}
        </p>
      </div>
    </el-card>

    <!-- 分类饼图 -->
    <el-card shadow="hover" class="stat-card">
      <template #header>
        <span class="text-sm font-medium">分类占比</span>
      </template>
      <div class="h-[180px]">
        <v-chart v-if="store.stats" :option="pieOption" autoresize style="height:100%" />
        <el-empty v-else description="暂无数据" :image-size="60" />
      </div>
    </el-card>

    <!-- 趋势折线图 -->
    <el-card shadow="hover" class="stat-card">
      <template #header>
        <span class="text-sm font-medium">{{ store.currentView === 'month' ? '每日' : '每日' }}趋势</span>
      </template>
      <div class="h-[180px]">
        <v-chart v-if="store.stats" :option="trendOption" autoresize style="height:100%" />
        <el-empty v-else description="暂无数据" :image-size="60" />
      </div>
    </el-card>
  </div>
</template>

<style scoped>
.stat-card {
  min-height: 240px;
}
</style>
```

- [ ] **Step 3: Commit**

```bash
git add frontend/src/components/bill/BillStatsPanel.vue frontend/src/composables/useBillStats.js
git commit -m "feat(bill): add BillStatsPanel with ECharts pie + trend charts"
```

---

### Task 13: 前端组件 — QuickBillBar.vue

**Files:**
- Create: `frontend/src/components/bill/QuickBillBar.vue`

**Interfaces:**
- Consumes: `useBillStore` (Task 11)
- Produces: 快速记账模板横条

- [ ] **Step 1: 创建 QuickBillBar.vue**

```vue
<script setup>
import { useBillStore } from '@/stores/bill'
import { ElMessageBox } from 'element-plus'

const store = useBillStore()

const emit = defineEmits(['quick-create'])

async function handleQuickClick(template) {
  try {
    await ElMessageBox.confirm(
      `${template.categoryIcon || ''} ${template.categoryName} · ¥${template.amount}`,
      template.source === 'AUTO_RECOMMEND' ? '常用记账' : template.name,
      {
        confirmButtonText: '确认记账',
        cancelButtonText: '取消',
        type: 'info'
      }
    )
    emit('quick-create', {
      amount: template.amount,
      categoryId: template.categoryId,
      saveAsTemplate: false
    })
  } catch {
    // 用户取消
  }
}
</script>

<template>
  <div class="quick-bill-bar mb-4" v-if="store.templates.length">
    <div class="flex items-center gap-2 overflow-x-auto py-2">
      <span class="text-xs text-gray-400 whitespace-nowrap">快速记账:</span>
      <el-button
        v-for="tpl in store.templates"
        :key="tpl.id || (tpl.categoryId + ':' + tpl.amount)"
        size="small"
        :type="tpl.source === 'AUTO_RECOMMEND' ? 'default' : 'primary'"
        plain
        @click="handleQuickClick(tpl)"
      >
        {{ tpl.categoryIcon }} {{ tpl.name || tpl.categoryName }} ¥{{ tpl.amount }}
      </el-button>
    </div>
  </div>
</template>

<style scoped>
.quick-bill-bar {
  overflow-x: auto;
  white-space: nowrap;
  scrollbar-width: thin;
}
</style>
```

- [ ] **Step 2: Commit**

```bash
git add frontend/src/components/bill/QuickBillBar.vue
git commit -m "feat(bill): add QuickBillBar component for one-click bill creation"
```

---

### Task 14: 前端组件 — BillListGroup.vue

**Files:**
- Create: `frontend/src/components/bill/BillListGroup.vue`

**Interfaces:**
- Consumes: `useBillStore` (Task 11)
- Produces: 按日期分组的账单列表

- [ ] **Step 1: 创建 BillListGroup.vue**

```vue
<script setup>
import { useBillStore } from '@/stores/bill'
import { ElMessageBox } from 'element-plus'
import { Edit, Delete } from '@element-plus/icons-vue'

const store = useBillStore()

const emit = defineEmits(['edit', 'quick-create'])

function handleEdit(bill) {
  emit('edit', bill)
}

async function handleDelete(bill) {
  try {
    await ElMessageBox.confirm('确定删除该条账单？', '删除确认', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
    await store.deleteBill(bill.id)
  } catch {
    // 取消
  }
}

/** 当天日期标签格式化 */
function dayLabel(dateStr) {
  const today = new Date().toISOString().slice(0, 10)
  const yesterday = new Date(Date.now() - 86400000).toISOString().slice(0, 10)
  if (dateStr === today) return '今天'
  if (dateStr === yesterday) return '昨天'
  // 格式化为 "7月5日"
  const [y, m, d] = dateStr.split('-')
  return `${parseInt(m)}月${parseInt(d)}日`
}

/** 当天该组金额合计 */
function dayTotal(bills) {
  return bills.reduce((sum, b) => sum + Number(b.amount), 0).toFixed(2)
}
</script>

<template>
  <div class="bill-list">
    <template v-if="store.groupedBills.length">
      <div
        v-for="[date, bills] in store.groupedBills"
        :key="date"
        class="date-group mb-4"
      >
        <!-- 日期头部 -->
        <div class="flex items-center justify-between py-2 px-1 border-b border-gray-100">
          <span class="text-sm font-semibold text-gray-700">
            📅 {{ dayLabel(date) }}
          </span>
          <span class="text-sm text-red-400 font-mono">
            ¥{{ dayTotal(bills) }}
          </span>
        </div>

        <!-- 账单条目 -->
        <div
          v-for="bill in bills"
          :key="bill.id"
          class="bill-item flex items-center justify-between py-3 px-1 hover:bg-blue-50 rounded transition-colors"
        >
          <div class="flex items-center gap-3">
            <span class="text-xl">{{ bill.categoryIcon || '📦' }}</span>
            <div>
              <p class="text-sm text-gray-800">
                {{ bill.remark || bill.categoryName }}
                <el-tag
                  v-if="bill.source === 'AUTO'"
                  size="small"
                  type="info"
                  class="ml-1"
                  style="transform: scale(0.8)"
                >自动</el-tag>
              </p>
              <p class="text-xs text-gray-400">{{ bill.categoryName }}</p>
            </div>
          </div>

          <div class="flex items-center gap-3">
            <span class="text-sm font-semibold" :class="bill.billType === 'EXPENSE' ? 'text-red-500' : 'text-green-500'">
              {{ bill.billType === 'EXPENSE' ? '-' : '+' }}¥{{ Number(bill.amount).toFixed(2) }}
            </span>
            <el-dropdown trigger="click" v-if="bill.source !== 'AUTO'">
              <el-button text size="small" type="default" class="!px-1">
                ···
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item @click="handleEdit(bill)">
                    <el-icon><Edit /></el-icon> 编辑
                  </el-dropdown-item>
                  <el-dropdown-item @click="handleDelete(bill)" divided>
                    <el-icon><Delete /></el-icon> 删除
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </div>
      </div>

      <!-- 分页 -->
      <div class="flex justify-center mt-4" v-if="store.billTotal > store.billPageSize">
        <el-pagination
          v-model:current-page="store.billPage"
          :page-size="store.billPageSize"
          :total="store.billTotal"
          layout="prev, pager, next"
          small
          @current-change="() => store.fetchBills()"
        />
      </div>
    </template>

    <el-empty v-else description="还没有记账记录，记第一笔 →" />
  </div>
</template>
```

- [ ] **Step 2: Commit**

```bash
git add frontend/src/components/bill/BillListGroup.vue
git commit -m "feat(bill): add BillListGroup with date-grouped list + edit/delete"
```

---

### Task 15: 前端组件 — BillFormDialog.vue

**Files:**
- Create: `frontend/src/components/bill/BillFormDialog.vue`

**Interfaces:**
- Consumes: `useBillStore` (Task 11)
- Produces: 记一笔/编辑弹窗

- [ ] **Step 1: 创建 BillFormDialog.vue**

```vue
<script setup>
import { ref, computed, watch } from 'vue'
import { useBillStore } from '@/stores/bill'

const store = useBillStore()

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  editBill: { type: Object, default: null },
  initialData: { type: Object, default: null }  // 快速记账预设
})

const emit = defineEmits(['update:modelValue'])

const formRef = ref(null)
const saving = ref(false)

const form = ref({
  amount: '',
  categoryId: null,
  date: new Date().toISOString().slice(0, 10),
  remark: '',
  tags: '',
  saveAsTemplate: false
})

const isEdit = computed(() => !!props.editBill)
const title = computed(() => isEdit.value ? '编辑账单' : '记一笔')

// 打开时填充数据
watch(() => props.modelValue, (val) => {
  if (val) {
    if (props.editBill) {
      form.value = {
        amount: String(props.editBill.amount || ''),
        categoryId: props.editBill.categoryId,
        date: props.editBill.date || '',
        remark: props.editBill.remark || '',
        tags: props.editBill.tags || '',
        saveAsTemplate: false
      }
    } else if (props.initialData) {
      form.value = {
        amount: String(props.initialData.amount || ''),
        categoryId: props.initialData.categoryId || null,
        date: new Date().toISOString().slice(0, 10),
        remark: '',
        tags: '',
        saveAsTemplate: props.initialData.saveAsTemplate || false
      }
    } else {
      form.value = {
        amount: '',
        categoryId: null,
        date: new Date().toISOString().slice(0, 10),
        remark: '',
        tags: '',
        saveAsTemplate: false
      }
    }
  }
})

async function handleSubmit() {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch { return }

  saving.value = true
  try {
    const data = {
      amount: Number(form.value.amount),
      categoryId: form.value.categoryId,
      date: form.value.date || undefined,
      remark: form.value.remark || undefined,
      tags: form.value.tags || undefined,
      saveAsTemplate: form.value.saveAsTemplate
    }

    if (isEdit.value) {
      await store.updateBill(props.editBill.id, data)
    } else {
      await store.createBill(data)
    }

    // 如果勾选了保存模板
    if (form.value.saveAsTemplate && !isEdit.value) {
      try {
        await store.createTemplate({
          name: form.value.remark || store.categories.find(c => c.id === form.value.categoryId)?.name || '快捷记账',
          amount: Number(form.value.amount),
          categoryId: form.value.categoryId
        })
      } catch {
        // 模板可能已存在，忽略
      }
    }

    emit('update:modelValue', false)
  } finally {
    saving.value = false
  }
}

function handleClose() {
  emit('update:modelValue', false)
}
</script>

<template>
  <el-dialog
    :model-value="modelValue"
    @update:model-value="emit('update:modelValue', $event)"
    :title="title"
    width="420px"
    :close-on-click-modal="false"
    destroy-on-close
  >
    <el-form ref="formRef" :model="form" label-width="70px" :disabled="saving">
      <el-form-item label="金额" prop="amount" :rules="[
        { required: true, message: '请输入金额', trigger: 'blur' },
        { pattern: /^\d+(\.\d{1,2})?$/, message: '金额格式不正确', trigger: 'blur' }
      ]">
        <el-input v-model="form.amount" placeholder="0.00" type="number" :min="0.01" :step="0.01">
          <template #prefix>¥</template>
        </el-input>
      </el-form-item>

      <el-form-item label="分类" prop="categoryId" :rules="[{ required: true, message: '请选择分类', trigger: 'change' }]">
        <el-select v-model="form.categoryId" placeholder="选择分类" class="w-full">
          <el-option
            v-for="cat in store.categories"
            :key="cat.id"
            :label="`${cat.icon || ''} ${cat.name}`"
            :value="cat.id"
          />
        </el-select>
      </el-form-item>

      <el-form-item label="日期">
        <el-date-picker v-model="form.date" type="date" placeholder="选择日期" class="w-full"
          format="YYYY-MM-DD" value-format="YYYY-MM-DD" />
      </el-form-item>

      <el-form-item label="备注">
        <el-input v-model="form.remark" placeholder="可选，如 午餐" maxlength="200" show-word-limit />
      </el-form-item>

      <el-form-item label="标签">
        <el-input v-model="form.tags" placeholder="可选，如 外卖,聚餐" maxlength="200" />
      </el-form-item>

      <el-form-item v-if="!isEdit">
        <el-checkbox v-model="form.saveAsTemplate">保存为快速记账模板</el-checkbox>
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="handleClose" :disabled="saving">取消</el-button>
      <el-button type="primary" @click="handleSubmit" :loading="saving">
        {{ isEdit ? '保存修改' : '记一笔' }}
      </el-button>
    </template>
  </el-dialog>
</template>
```

- [ ] **Step 2: Commit**

```bash
git add frontend/src/components/bill/BillFormDialog.vue
git commit -m "feat(bill): add BillFormDialog for create/edit bills"
```

---

### Task 16: 前端主页面 — 重写 Bill.vue

**Files:**
- Modify: `frontend/src/views/Bill.vue`

**Interfaces:**
- Consumes: 所有子组件 + Store

- [ ] **Step 1: 重写 Bill.vue**

```vue
<script setup>
import { ref, onMounted } from 'vue'
import { useBillStore } from '@/stores/bill'
import BillStatsPanel from '@/components/bill/BillStatsPanel.vue'
import QuickBillBar from '@/components/bill/QuickBillBar.vue'
import BillListGroup from '@/components/bill/BillListGroup.vue'
import BillFormDialog from '@/components/bill/BillFormDialog.vue'
import { Plus } from '@element-plus/icons-vue'

const store = useBillStore()

// 弹窗状态
const showForm = ref(false)
const editTarget = ref(null)
const quickData = ref(null)

// 初始化
onMounted(async () => {
  await Promise.all([
    store.fetchCategories(),
    store.fetchBills(),
    store.fetchStats(),
    store.fetchTemplates()
  ])
})

// 切换月/周视图
function handleViewChange(view) {
  store.setView(view)
  const now = new Date()
  if (view === 'month') {
    store.setDate(now.toISOString().slice(0, 7))
  } else {
    store.setDate(now.toISOString().slice(0, 10))
  }
  store.fetchBills()
  store.fetchStats()
}

// 记一笔
function handleAdd() {
  editTarget.value = null
  quickData.value = null
  showForm.value = true
}

// 快速记账
function handleQuickCreate(data) {
  quickData.value = data
  editTarget.value = null
  showForm.value = true
}

// 编辑
function handleEdit(bill) {
  editTarget.value = bill
  quickData.value = null
  showForm.value = true
}
</script>

<template>
  <div class="bill-page">
    <!-- 顶部工具栏 -->
    <div class="flex items-center justify-between mb-4">
      <h2 class="text-2xl font-semibold">💰 记账</h2>
      <div class="flex items-center gap-3">
        <el-radio-group v-model="store.currentView" size="small" @change="handleViewChange">
          <el-radio-button value="month">月</el-radio-button>
          <el-radio-button value="week">周</el-radio-button>
        </el-radio-group>
        <el-button type="primary" @click="handleAdd">
          <el-icon><Plus /></el-icon> 记一笔
        </el-button>
      </div>
    </div>

    <!-- 统计面板 -->
    <BillStatsPanel />

    <!-- 快速记账模板条 -->
    <QuickBillBar @quick-create="handleQuickCreate" />

    <!-- 账单列表（按日期分组） -->
    <el-card>
      <BillListGroup @edit="handleEdit" />
    </el-card>

    <!-- 记一笔弹窗 -->
    <BillFormDialog
      v-model="showForm"
      :edit-bill="editTarget"
      :initial-data="quickData"
    />
  </div>
</template>

<style scoped>
.bill-page {
  max-width: 1200px;
}
</style>
```

- [ ] **Step 2: 验证 vue-echarts 依赖**

检查 `frontend/package.json` 是否已有 `echarts` 和 `vue-echarts`，若没有则安装：

```bash
cd frontend && npm ls echarts vue-echarts 2>/dev/null || npm install echarts vue-echarts
```

- [ ] **Step 3: Commit**

```bash
git add frontend/src/views/Bill.vue
git commit -m "feat(bill): rewrite Bill.vue with stats panel + bill list + quick create"
```

---

### Task 17: 最终验证 + 端到端回归

**Files:**
- (无新增，验证已有代码)

- [ ] **Step 1: 运行全部后端测试**

```bash
cd backend && mvn test -pl youshu-web
```

预期：全部测试通过（Auth + Course + PeriodSetting + Plan + Bill 共约 63 个用例）

- [ ] **Step 2: 启动后端验证 Knife4j**

```bash
cd backend && mvn spring-boot:run -pl youshu-web
# 浏览器访问 http://localhost:8080/doc.html
# 确认 "账单" "分类" "固定支出" "快速记账模板" 四个 Tag 分组可见
```

- [ ] **Step 3: 启动前端验证页面**

```bash
cd frontend && npm run dev
# 浏览器访问 http://localhost:5173
# 登录后进入记账页面，确认：统计区显示、记一笔弹窗、账单列表
```

- [ ] **Step 4: Commit any final adjustments**

```bash
git status
git add -A
git diff --cached --stat  # 确认变更范围合理
git commit -m "chore(bill): final adjustments and e2e verification"
```
