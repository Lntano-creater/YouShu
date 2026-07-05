# 计划看板模块 — 实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 实现计划看板模块完整功能 — 后端 Plan CRUD + 子任务 + 状态流转 + 归档，前端三列看板 + 卡片展开 + 创建/编辑弹窗 + 归档抽屉。

**Architecture:** 后端 youshu-plan Maven 模块（依赖 youshu-common + security + course），跨模块调用 CourseService 验证关联课程；前端 PlanStore 管理状态，KanbanBoard → KanbanColumn → PlanCard 三层组件树，PlanEditDialog + ArchiveDrawer 两个弹窗/抽屉组件。

**Tech Stack:** Java 17 / Spring Boot 3.x / MyBatis-Plus 3.5.x / Knife4j / JUnit 5 + MockMvc + H2；Vue 3 / Pinia / Element Plus / Tailwind CSS

## Global Constraints

- userId 从 JWT 解析，不从前端参数取
- 所有数据查询带 userId 过滤
- 统一响应 `Result { code, message, data }`
- API 前缀 `/api/v1/`
- 后端优先：先写 Controller → Service → Mapper → Knife4j 调试 → 再写前端
- `@TableName` 使用反引号包裹表名（H2 兼容）
- 测试环境禁用 Flyway + DataInitializer（profile "test"）
- 业务异常返回 HTTP 200，通过 body.code 区分
- 实体用 `@Data`，DTO 用 `@Data`，VO 用 `@Data @Builder`

---

### Task 1: 创建 youshu-plan Maven 模块 + Flyway V2 迁移

**Files:**
- Create: `backend/youshu-plan/pom.xml`
- Create: `backend/youshu-web/src/main/resources/db/migration/V2__add_plan_archived.sql`

**Interfaces:**
- Produces: `com.youshu.plan` 包空间可用，PlanService / SubTaskService 接口供后续 Task 使用

- [ ] **Step 1: 创建 pom.xml**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.youshu</groupId>
        <artifactId>youshu-parent</artifactId>
        <version>1.0.0-SNAPSHOT</version>
    </parent>

    <artifactId>youshu-plan</artifactId>
    <name>youshu-plan</name>
    <description>计划领域 — 计划 CRUD、子任务、状态流转、归档</description>

    <dependencies>
        <dependency>
            <groupId>com.youshu</groupId>
            <artifactId>youshu-security</artifactId>
        </dependency>
        <dependency>
            <groupId>com.youshu</groupId>
            <artifactId>youshu-course</artifactId>
        </dependency>

        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>

        <dependency>
            <groupId>com.baomidou</groupId>
            <artifactId>mybatis-plus-spring-boot3-starter</artifactId>
        </dependency>

        <dependency>
            <groupId>com.mysql</groupId>
            <artifactId>mysql-connector-j</artifactId>
        </dependency>

        <dependency>
            <groupId>com.github.xiaoymin</groupId>
            <artifactId>knife4j-openapi3-jakarta-spring-boot-starter</artifactId>
        </dependency>
    </dependencies>
</project>
```

> 依赖 `youshu-course` 是为跨模块调用 `CourseService` 验证关联课程。

- [ ] **Step 2: 创建 Flyway V2 迁移脚本**

```sql
-- V2__add_plan_archived.sql
ALTER TABLE `plan`
    ADD COLUMN `is_archived` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否已归档'
    AFTER `status`;
```

- [ ] **Step 3: 验证 Maven 编译**

```bash
cd backend && mvn compile
```

Expected: BUILD SUCCESS

- [ ] **Step 4: Commit**

```bash
git add backend/youshu-plan/pom.xml backend/youshu-web/src/main/resources/db/migration/V2__add_plan_archived.sql
git commit -m "feat(plan): 创建 youshu-plan Maven 模块 + 添加 is_archived 字段"
```

---

### Task 2: 创建实体类 + Mapper

**Files:**
- Create: `backend/youshu-plan/src/main/java/com/youshu/plan/entity/Plan.java`
- Create: `backend/youshu-plan/src/main/java/com/youshu/plan/entity/SubTask.java`
- Create: `backend/youshu-plan/src/main/java/com/youshu/plan/mapper/PlanMapper.java`
- Create: `backend/youshu-plan/src/main/java/com/youshu/plan/mapper/SubTaskMapper.java`

**Interfaces:**
- Produces: `Plan` entity (与 `plan` 表映射), `SubTask` entity (与 `sub_task` 表映射), `PlanMapper extends BaseMapper<Plan>`, `SubTaskMapper extends BaseMapper<SubTask>`

- [ ] **Step 1: 创建 Plan.java**

```java
package com.youshu.plan.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 计划实体
 */
@Data
@TableName("`plan`")
public class Plan {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属用户 */
    private Long userId;

    /** 标题 */
    private String title;

    /** 描述（支持 Markdown） */
    private String description;

    /** 截止日期 */
    private LocalDateTime deadline;

    /** 重要性：URGENT/IMPORTANT/NORMAL */
    private String importance;

    /** 状态：TODO/IN_PROGRESS/DONE */
    private String status;

    /** 是否已归档 */
    private Boolean isArchived;

    /** 关联课程 ID */
    private Long courseId;

    /** 关联类型：HOMEWORK/EXAM/PROJECT/OTHER */
    private String relationType;

    /** 预计耗时（小时） */
    private Float estimatedHours;

    /** 完成时间 */
    private LocalDateTime completedAt;

    /** 创建时间 */
    private LocalDateTime createdAt;
}
```

- [ ] **Step 2: 创建 SubTask.java**

```java
package com.youshu.plan.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 子任务实体
 */
@Data
@TableName("`sub_task`")
public class SubTask {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属计划 */
    private Long planId;

    /** 子任务标题 */
    private String title;

    /** 是否完成 */
    private Boolean isCompleted;

    /** 排序序号 */
    private Integer sortOrder;

    /** 创建时间 */
    private LocalDateTime createdAt;
}
```

- [ ] **Step 3: 创建 PlanMapper.java**

```java
package com.youshu.plan.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.youshu.plan.entity.Plan;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PlanMapper extends BaseMapper<Plan> {
}
```

- [ ] **Step 4: 创建 SubTaskMapper.java**

```java
package com.youshu.plan.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.youshu.plan.entity.SubTask;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SubTaskMapper extends BaseMapper<SubTask> {
}
```

- [ ] **Step 5: 验证编译**

```bash
cd backend && mvn compile
```

Expected: BUILD SUCCESS

- [ ] **Step 6: Commit**

```bash
git add backend/youshu-plan/src/
git commit -m "feat(plan): 添加 Plan + SubTask 实体和 Mapper"
```

---

### Task 3: 创建 DTOs

**Files:**
- Create: `backend/youshu-plan/src/main/java/com/youshu/plan/model/dto/PlanRequest.java`
- Create: `backend/youshu-plan/src/main/java/com/youshu/plan/model/dto/PlanVO.java`
- Create: `backend/youshu-plan/src/main/java/com/youshu/plan/model/dto/SubTaskVO.java`
- Create: `backend/youshu-plan/src/main/java/com/youshu/plan/model/dto/PlanStatusRequest.java`

**Interfaces:**
- Produces: `PlanRequest` (创建/更新请求, 含 subtasks 列表), `PlanVO` (响应, 含 subTasks + isOverdue + courseName), `SubTaskVO` (子任务视图), `PlanStatusRequest` (状态变更 {status})

- [ ] **Step 1: 创建 PlanRequest.java**

```java
package com.youshu.plan.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 计划创建/更新请求
 */
@Data
public class PlanRequest {

    @NotBlank(message = "标题不能为空")
    @Size(max = 200, message = "标题不能超过 200 字")
    private String title;

    @Size(max = 2000, message = "描述不能超过 2000 字")
    private String description;

    @NotNull(message = "截止日期不能为空")
    private LocalDateTime deadline;

    @NotBlank(message = "重要性不能为空")
    private String importance;

    private String status;

    private Long courseId;

    private String relationType;

    private Float estimatedHours;

    /** 子任务列表（创建时可选） */
    private List<SubTaskTitle> subtasks;

    @Data
    public static class SubTaskTitle {
        @NotBlank(message = "子任务标题不能为空")
        @Size(max = 200)
        private String title;
    }
}
```

- [ ] **Step 2: 创建 SubTaskVO.java**

```java
package com.youshu.plan.model.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 子任务视图
 */
@Data
@Builder
public class SubTaskVO {

    private Long id;
    private Long planId;
    private String title;
    private Boolean isCompleted;
    private Integer sortOrder;
    private LocalDateTime createdAt;
}
```

- [ ] **Step 3: 创建 PlanVO.java**

```java
package com.youshu.plan.model.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 计划视图（含子任务列表）
 */
@Data
@Builder
public class PlanVO {

    private Long id;
    private Long userId;
    private String title;
    private String description;
    private LocalDateTime deadline;
    private String importance;
    private String status;
    private Boolean isArchived;

    /** 关联课程 */
    private Long courseId;
    private String courseName;

    private String relationType;
    private Float estimatedHours;

    /** 是否超期：deadline < now && status != DONE */
    private Boolean isOverdue;

    /** 子任务列表 */
    private List<SubTaskVO> subtasks;

    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
}
```

- [ ] **Step 4: 创建 PlanStatusRequest.java**

```java
package com.youshu.plan.model.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 计划状态变更请求
 */
@Data
public class PlanStatusRequest {

    @NotBlank(message = "状态不能为空")
    private String status;
}
```

- [ ] **Step 5: 验证编译**

```bash
cd backend && mvn compile
```

Expected: BUILD SUCCESS

- [ ] **Step 6: Commit**

```bash
git add backend/youshu-plan/src/main/java/com/youshu/plan/model/
git commit -m "feat(plan): 添加 DTO（PlanRequest/PlanVO/SubTaskVO/PlanStatusRequest）"
```

---

### Task 4: 创建 PlanService + SubTaskService

**Files:**
- Create: `backend/youshu-plan/src/main/java/com/youshu/plan/service/PlanService.java`
- Create: `backend/youshu-plan/src/main/java/com/youshu/plan/service/impl/PlanServiceImpl.java`
- Create: `backend/youshu-plan/src/main/java/com/youshu/plan/service/SubTaskService.java`
- Create: `backend/youshu-plan/src/main/java/com/youshu/plan/service/impl/SubTaskServiceImpl.java`

**Interfaces:**
- Consumes: `UserContext.getUserId()`, `CourseService.getCourse(id)` (跨模块), `PlanMapper`, `SubTaskMapper`
- Produces:
  - `PlanService`: `listPlans()` → `List<PlanVO>`, `getPlan(id)` → `PlanVO`, `createPlan(PlanRequest)` → `PlanVO`, `updatePlan(id, PlanRequest)` → `PlanVO`, `deletePlan(id)`, `updateStatus(id, status)`, `archivePlan(id)`, `archiveAllDone()`, `unarchivePlan(id)`, `listArchived(page, pageSize)` → `Page<PlanVO>`
  - `SubTaskService`: `addSubTask(planId, title)` → `SubTaskVO`, `toggleSubTask(subtaskId)`, `updateSubTask(id, title)`, `deleteSubTask(id)`

- [ ] **Step 1: 创建 PlanService.java 接口**

```java
package com.youshu.plan.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.youshu.plan.model.dto.PlanRequest;
import com.youshu.plan.model.dto.PlanVO;

import java.util.List;

/**
 * 计划服务接口
 */
public interface PlanService {

    /** 查询看板列表（不含已归档），按 importance + isOverdue + deadline 排序 */
    List<PlanVO> listPlans();

    /** 查询单条计划 */
    PlanVO getPlan(Long id);

    /** 创建计划 */
    PlanVO createPlan(PlanRequest request);

    /** 更新计划 */
    PlanVO updatePlan(Long id, PlanRequest request);

    /** 删除计划（级联删除子任务） */
    void deletePlan(Long id);

    /** 更新计划状态 */
    PlanVO updateStatus(Long id, String status);

    /** 归档单个计划（仅 DONE 状态） */
    void archivePlan(Long id);

    /** 一键归档全部 DONE 计划 */
    int archiveAllDone();

    /** 取消归档（状态变为 TODO） */
    PlanVO unarchivePlan(Long id);

    /** 已归档列表（分页） */
    Page<PlanVO> listArchived(int page, int pageSize);
}
```

- [ ] **Step 2: 创建 SubTaskService.java 接口**

```java
package com.youshu.plan.service;

import com.youshu.plan.model.dto.SubTaskVO;

/**
 * 子任务服务接口
 */
public interface SubTaskService {

    /** 添加子任务 */
    SubTaskVO addSubTask(Long planId, String title);

    /** 勾选/取消子任务 */
    SubTaskVO toggleSubTask(Long id);

    /** 更新子任务标题 */
    SubTaskVO updateSubTask(Long id, String title);

    /** 删除子任务 */
    void deleteSubTask(Long id);
}
```

- [ ] **Step 3: 创建 PlanServiceImpl.java**

```java
package com.youshu.plan.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.plugins.pagination.PageDTO;
import com.youshu.common.exception.BusinessException;
import com.youshu.course.model.dto.CourseVO;
import com.youshu.course.service.CourseService;
import com.youshu.plan.entity.Plan;
import com.youshu.plan.entity.SubTask;
import com.youshu.plan.mapper.PlanMapper;
import com.youshu.plan.mapper.SubTaskMapper;
import com.youshu.plan.model.dto.PlanRequest;
import com.youshu.plan.model.dto.PlanVO;
import com.youshu.plan.model.dto.SubTaskVO;
import com.youshu.plan.service.PlanService;
import com.youshu.security.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 计划服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlanServiceImpl implements PlanService {

    private final PlanMapper planMapper;
    private final SubTaskMapper subTaskMapper;
    private final CourseService courseService;

    @Override
    public List<PlanVO> listPlans() {
        Long userId = UserContext.getUserId();
        List<Plan> plans = planMapper.selectList(
                new LambdaQueryWrapper<Plan>()
                        .eq(Plan::getUserId, userId)
                        .eq(Plan::getIsArchived, false)
        );

        List<PlanVO> vos = plans.stream()
                .map(this::toVO)
                .collect(Collectors.toList());

        // 排序：importance 优先级 → isOverdue → deadline ASC
        vos.sort(Comparator
                .comparing(PlanVO::getImportance, (a, b) -> importanceRank(a) - importanceRank(b))
                .thenComparing(PlanVO::getIsOverdue, Comparator.reverseOrder())
                .thenComparing(PlanVO::getDeadline, Comparator.nullsLast(Comparator.naturalOrder()))
        );

        return vos;
    }

    @Override
    public PlanVO getPlan(Long id) {
        Plan plan = getOwnedPlan(id);
        return toVO(plan);
    }

    @Override
    @Transactional
    public PlanVO createPlan(PlanRequest request) {
        Long userId = UserContext.getUserId();

        Plan plan = new Plan();
        plan.setUserId(userId);
        fillPlanFromRequest(plan, request);
        plan.setIsArchived(false);
        plan.setCreatedAt(LocalDateTime.now());

        planMapper.insert(plan);

        // 创建时一并创建子任务
        if (request.getSubtasks() != null && !request.getSubtasks().isEmpty()) {
            createSubtasks(plan.getId(), request.getSubtasks());
        }

        log.info("计划创建成功: userId={}, planId={}, title={}", userId, plan.getId(), plan.getTitle());
        return toVO(plan);
    }

    @Override
    @Transactional
    public PlanVO updatePlan(Long id, PlanRequest request) {
        Plan plan = getOwnedPlan(id);
        fillPlanFromRequest(plan, request);

        planMapper.updateById(plan);

        log.info("计划更新成功: planId={}, title={}", id, plan.getTitle());
        return toVO(plan);
    }

    @Override
    @Transactional
    public void deletePlan(Long id) {
        Plan plan = getOwnedPlan(id);

        // 级联删除子任务
        subTaskMapper.delete(new LambdaQueryWrapper<SubTask>()
                .eq(SubTask::getPlanId, id));

        planMapper.deleteById(id);
        log.info("计划删除成功: planId={}", id);
    }

    @Override
    @Transactional
    public PlanVO updateStatus(Long id, String status) {
        Plan plan = getOwnedPlan(id);
        plan.setStatus(status);

        if ("DONE".equals(status)) {
            plan.setCompletedAt(LocalDateTime.now());
        } else {
            plan.setCompletedAt(null);
        }

        planMapper.updateById(plan);
        log.info("计划状态更新: planId={}, status={}", id, status);
        return toVO(plan);
    }

    @Override
    @Transactional
    public void archivePlan(Long id) {
        Plan plan = getOwnedPlan(id);
        if (!"DONE".equals(plan.getStatus())) {
            throw new BusinessException("只有已完成的任务才能归档");
        }
        plan.setIsArchived(true);
        planMapper.updateById(plan);
    }

    @Override
    @Transactional
    public int archiveAllDone() {
        Long userId = UserContext.getUserId();
        List<Plan> donePlans = planMapper.selectList(
                new LambdaQueryWrapper<Plan>()
                        .eq(Plan::getUserId, userId)
                        .eq(Plan::getStatus, "DONE")
                        .eq(Plan::getIsArchived, false)
        );

        for (Plan plan : donePlans) {
            plan.setIsArchived(true);
            planMapper.updateById(plan);
        }
        log.info("一键归档: userId={}, count={}", userId, donePlans.size());
        return donePlans.size();
    }

    @Override
    @Transactional
    public PlanVO unarchivePlan(Long id) {
        Plan plan = getOwnedPlan(id);
        if (!plan.getIsArchived()) {
            throw new BusinessException("该计划未归档");
        }
        plan.setIsArchived(false);
        plan.setStatus("TODO");
        plan.setCompletedAt(null);
        planMapper.updateById(plan);
        log.info("取消归档: planId={}", id);
        return toVO(plan);
    }

    @Override
    public Page<PlanVO> listArchived(int page, int pageSize) {
        Long userId = UserContext.getUserId();
        Page<Plan> result = planMapper.selectPage(
                PageDTO.of(page, pageSize),
                new LambdaQueryWrapper<Plan>()
                        .eq(Plan::getUserId, userId)
                        .eq(Plan::getIsArchived, true)
                        .orderByDesc(Plan::getCompletedAt)
        );

        List<PlanVO> vos = result.getRecords().stream()
                .map(this::toVO)
                .collect(Collectors.toList());

        Page<PlanVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        voPage.setRecords(vos);
        return voPage;
    }

    // ========== 私有方法 ==========

    private Plan getOwnedPlan(Long id) {
        Long userId = UserContext.getUserId();
        Plan plan = planMapper.selectById(id);
        if (plan == null) {
            throw new BusinessException(404, "计划不存在");
        }
        if (!plan.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权访问该计划");
        }
        return plan;
    }

    private void fillPlanFromRequest(Plan plan, PlanRequest request) {
        plan.setTitle(request.getTitle());
        plan.setDescription(request.getDescription());
        plan.setDeadline(request.getDeadline());
        plan.setImportance(StringUtils.hasText(request.getImportance())
                ? request.getImportance() : "NORMAL");
        plan.setStatus(StringUtils.hasText(request.getStatus())
                ? request.getStatus() : "TODO");
        plan.setCourseId(request.getCourseId());
        plan.setRelationType(request.getRelationType());
        plan.setEstimatedHours(request.getEstimatedHours());
    }

    private void createSubtasks(Long planId, List<PlanRequest.SubTaskTitle> titles) {
        for (int i = 0; i < titles.size(); i++) {
            SubTask st = new SubTask();
            st.setPlanId(planId);
            st.setTitle(titles.get(i).getTitle());
            st.setIsCompleted(false);
            st.setSortOrder(i + 1);
            st.setCreatedAt(LocalDateTime.now());
            subTaskMapper.insert(st);
        }
    }

    private PlanVO toVO(Plan plan) {
        List<SubTask> subtasks = subTaskMapper.selectList(
                new LambdaQueryWrapper<SubTask>()
                        .eq(SubTask::getPlanId, plan.getId())
                        .orderByAsc(SubTask::getSortOrder)
        );

        List<SubTaskVO> subTaskVOs = subtasks.stream()
                .map(st -> SubTaskVO.builder()
                        .id(st.getId())
                        .planId(st.getPlanId())
                        .title(st.getTitle())
                        .isCompleted(st.getIsCompleted())
                        .sortOrder(st.getSortOrder())
                        .createdAt(st.getCreatedAt())
                        .build())
                .collect(Collectors.toList());

        String courseName = null;
        if (plan.getCourseId() != null) {
            try {
                CourseVO course = courseService.getCourse(plan.getCourseId());
                if (course != null) {
                    courseName = course.getName();
                }
            } catch (Exception e) {
                // 课程已删除，courseId 保留但 name 为空
                courseName = null;
            }
        }

        boolean isOverdue = plan.getDeadline() != null
                && plan.getDeadline().isBefore(LocalDateTime.now())
                && !"DONE".equals(plan.getStatus());

        return PlanVO.builder()
                .id(plan.getId())
                .userId(plan.getUserId())
                .title(plan.getTitle())
                .description(plan.getDescription())
                .deadline(plan.getDeadline())
                .importance(plan.getImportance())
                .status(plan.getStatus())
                .isArchived(plan.getIsArchived())
                .courseId(plan.getCourseId())
                .courseName(courseName)
                .relationType(plan.getRelationType())
                .estimatedHours(plan.getEstimatedHours())
                .isOverdue(isOverdue)
                .subtasks(subTaskVOs)
                .completedAt(plan.getCompletedAt())
                .createdAt(plan.getCreatedAt())
                .build();
    }

    private static int importanceRank(String imp) {
        return switch (imp) {
            case "URGENT" -> 0;
            case "IMPORTANT" -> 1;
            default -> 2;
        };
    }
}
```

- [ ] **Step 4: 创建 SubTaskServiceImpl.java**

```java
package com.youshu.plan.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.youshu.common.exception.BusinessException;
import com.youshu.plan.entity.Plan;
import com.youshu.plan.entity.SubTask;
import com.youshu.plan.mapper.PlanMapper;
import com.youshu.plan.mapper.SubTaskMapper;
import com.youshu.plan.model.dto.SubTaskVO;
import com.youshu.plan.service.SubTaskService;
import com.youshu.security.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 子任务服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SubTaskServiceImpl implements SubTaskService {

    private final SubTaskMapper subTaskMapper;
    private final PlanMapper planMapper;

    @Override
    @Transactional
    public SubTaskVO addSubTask(Long planId, String title) {
        Plan plan = getOwnedPlan(planId);

        // 获取当前最大 sortOrder
        Long count = subTaskMapper.selectCount(
                new LambdaQueryWrapper<SubTask>().eq(SubTask::getPlanId, planId));

        SubTask st = new SubTask();
        st.setPlanId(planId);
        st.setTitle(title);
        st.setIsCompleted(false);
        st.setSortOrder(count.intValue() + 1);
        st.setCreatedAt(LocalDateTime.now());
        subTaskMapper.insert(st);

        log.info("子任务创建: planId={}, subTaskId={}", planId, st.getId());
        return SubTaskVO.builder()
                .id(st.getId()).planId(st.getPlanId())
                .title(st.getTitle()).isCompleted(st.getIsCompleted())
                .sortOrder(st.getSortOrder()).createdAt(st.getCreatedAt())
                .build();
    }

    @Override
    @Transactional
    public SubTaskVO toggleSubTask(Long id) {
        SubTask st = getOwnedSubTask(id);
        st.setIsCompleted(!st.getIsCompleted());
        subTaskMapper.updateById(st);
        return SubTaskVO.builder()
                .id(st.getId()).planId(st.getPlanId())
                .title(st.getTitle()).isCompleted(st.getIsCompleted())
                .sortOrder(st.getSortOrder()).createdAt(st.getCreatedAt())
                .build();
    }

    @Override
    @Transactional
    public SubTaskVO updateSubTask(Long id, String title) {
        SubTask st = getOwnedSubTask(id);
        st.setTitle(title);
        subTaskMapper.updateById(st);
        return SubTaskVO.builder()
                .id(st.getId()).planId(st.getPlanId())
                .title(st.getTitle()).isCompleted(st.getIsCompleted())
                .sortOrder(st.getSortOrder()).createdAt(st.getCreatedAt())
                .build();
    }

    @Override
    @Transactional
    public void deleteSubTask(Long id) {
        getOwnedSubTask(id);
        subTaskMapper.deleteById(id);
        log.info("子任务删除: subTaskId={}", id);
    }

    private SubTask getOwnedSubTask(Long id) {
        SubTask st = subTaskMapper.selectById(id);
        if (st == null) {
            throw new BusinessException(404, "子任务不存在");
        }
        // 验证子任务所属计划属于当前用户
        getOwnedPlan(st.getPlanId());
        return st;
    }

    private Plan getOwnedPlan(Long planId) {
        Long userId = UserContext.getUserId();
        Plan plan = planMapper.selectById(planId);
        if (plan == null) {
            throw new BusinessException(404, "计划不存在");
        }
        if (!plan.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权访问该计划");
        }
        return plan;
    }
}
```

- [ ] **Step 5: 验证编译**

```bash
cd backend && mvn compile
```

Expected: BUILD SUCCESS

- [ ] **Step 6: Commit**

```bash
git add backend/youshu-plan/src/main/java/com/youshu/plan/service/
git commit -m "feat(plan): 实现 PlanService + SubTaskService（CRUD + 状态流转 + 归档 + 子任务）"
```

---

### Task 5: 创建 PlanController

**Files:**
- Create: `backend/youshu-plan/src/main/java/com/youshu/plan/controller/PlanController.java`

**Interfaces:**
- Consumes: `PlanService`, `SubTaskService`
- Produces: REST API 端点（看板列表、CRUD、状态流转、归档、子任务操作等 13 个端点）

- [ ] **Step 1: 创建 PlanController.java**

```java
package com.youshu.plan.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.youshu.common.Result;
import com.youshu.plan.model.dto.PlanRequest;
import com.youshu.plan.model.dto.PlanStatusRequest;
import com.youshu.plan.model.dto.PlanVO;
import com.youshu.plan.model.dto.SubTaskVO;
import com.youshu.plan.service.PlanService;
import com.youshu.plan.service.SubTaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 计划接口 — CRUD + 状态流转 + 归档 + 子任务
 */
@Tag(name = "计划", description = "计划 CRUD、状态流转、归档、子任务管理")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class PlanController {

    private final PlanService planService;
    private final SubTaskService subTaskService;

    @Operation(summary = "看板列表（不含已归档）")
    @GetMapping("/plans")
    public Result<List<PlanVO>> list() {
        List<PlanVO> plans = planService.listPlans();
        return Result.ok(plans);
    }

    @Operation(summary = "查询计划详情")
    @GetMapping("/plans/{id}")
    public Result<PlanVO> get(@PathVariable Long id) {
        PlanVO vo = planService.getPlan(id);
        return Result.ok(vo);
    }

    @Operation(summary = "创建计划")
    @PostMapping("/plans")
    public Result<PlanVO> create(@Valid @RequestBody PlanRequest request) {
        PlanVO vo = planService.createPlan(request);
        return Result.ok(vo, "计划创建成功");
    }

    @Operation(summary = "更新计划")
    @PutMapping("/plans/{id}")
    public Result<PlanVO> update(@PathVariable Long id, @Valid @RequestBody PlanRequest request) {
        PlanVO vo = planService.updatePlan(id, request);
        return Result.ok(vo, "计划更新成功");
    }

    @Operation(summary = "删除计划")
    @DeleteMapping("/plans/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        planService.deletePlan(id);
        return Result.ok(null, "计划删除成功");
    }

    @Operation(summary = "更新计划状态")
    @PatchMapping("/plans/{id}/status")
    public Result<PlanVO> updateStatus(@PathVariable Long id, @Valid @RequestBody PlanStatusRequest request) {
        PlanVO vo = planService.updateStatus(id, request.getStatus());
        return Result.ok(vo, "状态更新成功");
    }

    @Operation(summary = "归档单个计划")
    @PatchMapping("/plans/{id}/archive")
    public Result<Void> archive(@PathVariable Long id) {
        planService.archivePlan(id);
        return Result.ok(null, "归档成功");
    }

    @Operation(summary = "一键归档全部已完成计划")
    @PatchMapping("/plans/archive-all")
    public Result<Map<String, Integer>> archiveAll() {
        int count = planService.archiveAllDone();
        return Result.ok(Map.of("count", count), "一键归档成功");
    }

    @Operation(summary = "取消归档")
    @PatchMapping("/plans/{id}/unarchive")
    public Result<PlanVO> unarchive(@PathVariable Long id) {
        PlanVO vo = planService.unarchivePlan(id);
        return Result.ok(vo, "已恢复到看板");
    }

    @Operation(summary = "已归档列表")
    @GetMapping("/plans/archived")
    public Result<Page<PlanVO>> archived(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        Page<PlanVO> result = planService.listArchived(page, pageSize);
        return Result.ok(result);
    }

    @Operation(summary = "添加子任务")
    @PostMapping("/plans/{planId}/subtasks")
    public Result<SubTaskVO> addSubTask(@PathVariable Long planId, @RequestBody Map<String, String> body) {
        SubTaskVO vo = subTaskService.addSubTask(planId, body.get("title"));
        return Result.ok(vo, "子任务添加成功");
    }

    @Operation(summary = "勾选/取消子任务")
    @PatchMapping("/subtasks/{id}/toggle")
    public Result<SubTaskVO> toggleSubTask(@PathVariable Long id) {
        SubTaskVO vo = subTaskService.toggleSubTask(id);
        return Result.ok(vo);
    }

    @Operation(summary = "更新子任务标题")
    @PutMapping("/subtasks/{id}")
    public Result<SubTaskVO> updateSubTask(@PathVariable Long id, @RequestBody Map<String, String> body) {
        SubTaskVO vo = subTaskService.updateSubTask(id, body.get("title"));
        return Result.ok(vo);
    }

    @Operation(summary = "删除子任务")
    @DeleteMapping("/subtasks/{id}")
    public Result<Void> deleteSubTask(@PathVariable Long id) {
        subTaskService.deleteSubTask(id);
        return Result.ok(null, "子任务删除成功");
    }
}
```

- [ ] **Step 2: 验证编译**

```bash
cd backend && mvn compile
```

Expected: BUILD SUCCESS

- [ ] **Step 3: Commit**

```bash
git add backend/youshu-plan/src/main/java/com/youshu/plan/controller/
git commit -m "feat(plan): 添加 PlanController（13 个 API 端点：CRUD + 状态 + 归档 + 子任务）"
```

---

### Task 6: 全量编译 + Knife4j 调试

- [ ] **Step 1: 项目 install**

当前已有 youshu-plan 依赖在父 POM 和 web POM 中。直接 install：

```bash
cd backend && mvn install -DskipTests
```

Expected: BUILD SUCCESS

- [ ] **Step 2: 启动应用**

```bash
cd backend/youshu-web && mvn spring-boot:run
```

Expected: 应用正常启动，无报错

- [ ] **Step 3: 打开 Knife4j 验证 API 文档**

浏览器访问 `http://localhost:8080/doc.html`，确认"计划"分组下有 13 个端点，展开端点确认参数和响应结构正确。

- [ ] **Step 4: 快速 Smoke Test（Knife4j 调试）**

登录获取 token → 创建计划 → 查询看板列表 → 添加子任务 → 勾选子任务 → 修改状态 → 归档 → 查看归档列表 → 取消归档 → 删除

- [ ] **Step 5: Commit**

```bash
# 如有修改，commit
```

---

### Task 7: 集成测试

**Files:**
- Create: `backend/youshu-web/src/test/java/com/youshu/PlanControllerTest.java`

**Interfaces:**
- Consumes: `BaseIntegrationTest` (H2 数据库, adminToken, userToken, adminId, userId, mockMvc, objectMapper)

- [ ] **Step 1: 配置 BaseIntegrationTest 清理计划 + 子任务表**

先更新 `BaseIntegrationTest.java` 的 setUp() 方法，增加 plan 和 sub_task 表的清理：

```java
// 在 setUp() 方法中添加，在清理 course 之前
jdbcTemplate.execute("DELETE FROM sub_task");
jdbcTemplate.execute("DELETE FROM `plan`");

// 在重置自增部分添加
jdbcTemplate.execute("ALTER TABLE `plan` ALTER COLUMN id RESTART WITH 1");
jdbcTemplate.execute("ALTER TABLE sub_task ALTER COLUMN id RESTART WITH 1");
```

- [ ] **Step 2: 创建 PlanControllerTest.java**

```java
package com.youshu;

import com.youshu.plan.model.dto.PlanRequest;
import com.youshu.plan.model.dto.PlanStatusRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 计划接口集成测试
 */
@DisplayName("PlanController 集成测试")
class PlanControllerTest extends BaseIntegrationTest {

    private String createTestPlan(String title) throws Exception {
        PlanRequest request = new PlanRequest();
        request.setTitle(title);
        request.setDeadline(LocalDateTime.now().plusDays(7));
        request.setImportance("NORMAL");

        String response = mockMvc.perform(post("/api/v1/plans")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("data").get("id").asText();
    }

    // ===== 创建计划 =====

    @Nested
    @DisplayName("POST /api/v1/plans — 创建计划")
    class CreatePlan {

        @Test
        @DisplayName("正常创建 → 返回 PlanVO")
        void shouldCreatePlan() throws Exception {
            PlanRequest request = new PlanRequest();
            request.setTitle("复习期末考试");
            request.setDescription("覆盖第1-8章");
            request.setDeadline(LocalDateTime.now().plusDays(14));
            request.setImportance("URGENT");
            request.setEstimatedHours(10.0f);

            mockMvc.perform(post("/api/v1/plans")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.title").value("复习期末考试"))
                    .andExpect(jsonPath("$.data.importance").value("URGENT"))
                    .andExpect(jsonPath("$.data.isOverdue").value(false));
        }

        @Test
        @DisplayName("创建时带子任务 → 返回 PlanVO 含子任务列表")
        void shouldCreateWithSubtasks() throws Exception {
            PlanRequest request = new PlanRequest();
            request.setTitle("完成大作业");
            request.setDeadline(LocalDateTime.now().plusDays(7));
            request.setImportance("IMPORTANT");

            PlanRequest.SubTaskTitle st1 = new PlanRequest.SubTaskTitle();
            st1.setTitle("需求分析");
            PlanRequest.SubTaskTitle st2 = new PlanRequest.SubTaskTitle();
            st2.setTitle("编码实现");
            request.setSubtasks(List.of(st1, st2));

            mockMvc.perform(post("/api/v1/plans")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.subtasks.length()").value(2))
                    .andExpect(jsonPath("$.data.subtasks[0].title").value("需求分析"));
        }

        @Test
        @DisplayName("标题为空 → 校验失败")
        void shouldFailWithEmptyTitle() throws Exception {
            PlanRequest request = new PlanRequest();
            request.setTitle("");
            request.setDeadline(LocalDateTime.now().plusDays(1));
            request.setImportance("NORMAL");

            mockMvc.perform(post("/api/v1/plans")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("未登录 → 401")
        void shouldFailWithoutAuth() throws Exception {
            PlanRequest request = new PlanRequest();
            request.setTitle("test");
            request.setDeadline(LocalDateTime.now().plusDays(1));
            request.setImportance("NORMAL");

            mockMvc.perform(post("/api/v1/plans")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().is(401));
        }
    }

    // ===== 看板列表 =====

    @Nested
    @DisplayName("GET /api/v1/plans — 看板列表")
    class ListPlans {

        @Test
        @DisplayName("查询看板 → 返回所有未归档计划")
        void shouldListAllActivePlans() throws Exception {
            createTestPlan("任务A");
            createTestPlan("任务B");

            mockMvc.perform(get("/api/v1/plans")
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.length()").value(2));
        }

        @Test
        @DisplayName("用户隔离 → 只返回自己的计划")
        void shouldIsolateByUser() throws Exception {
            createTestPlan("user_plan");

            mockMvc.perform(get("/api/v1/plans")
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.length()").value(0));
        }

        @Test
        @DisplayName("超期任务 → isOverdue 为 true")
        void shouldMarkOverdue() throws Exception {
            PlanRequest request = new PlanRequest();
            request.setTitle("已过期的任务");
            request.setDeadline(LocalDateTime.now().minusDays(1));
            request.setImportance("URGENT");

            mockMvc.perform(post("/api/v1/plans")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk());

            mockMvc.perform(get("/api/v1/plans")
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data[0].isOverdue").value(true));
        }
    }

    // ===== 更新计划 =====

    @Nested
    @DisplayName("PUT /api/v1/plans/{id} — 更新计划")
    class UpdatePlan {

        @Test
        @DisplayName("正常更新 → 返回更新后 VO")
        void shouldUpdatePlan() throws Exception {
            String id = createTestPlan("旧标题");

            PlanRequest request = new PlanRequest();
            request.setTitle("新标题");
            request.setDeadline(LocalDateTime.now().plusDays(30));
            request.setImportance("URGENT");

            mockMvc.perform(put("/api/v1/plans/" + id)
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.title").value("新标题"))
                    .andExpect(jsonPath("$.data.importance").value("URGENT"));
        }

        @Test
        @DisplayName("跨用户更新 → 403")
        void shouldFailCrossUser() throws Exception {
            String id = createTestPlan("user_plan");

            PlanRequest request = new PlanRequest();
            request.setTitle("hacked");
            request.setDeadline(LocalDateTime.now().plusDays(1));
            request.setImportance("NORMAL");

            mockMvc.perform(put("/api/v1/plans/" + id)
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(403));
        }
    }

    // ===== 删除计划 =====

    @Nested
    @DisplayName("DELETE /api/v1/plans/{id} — 删除计划")
    class DeletePlan {

        @Test
        @DisplayName("正常删除 → 成功")
        void shouldDeletePlan() throws Exception {
            String id = createTestPlan("待删任务");

            mockMvc.perform(delete("/api/v1/plans/" + id)
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            // 验证已删除
            mockMvc.perform(get("/api/v1/plans/" + id)
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(jsonPath("$.code").value(404));
        }

        @Test
        @DisplayName("跨用户删除 → 403")
        void shouldFailCrossUser() throws Exception {
            String id = createTestPlan("user_plan");

            mockMvc.perform(delete("/api/v1/plans/" + id)
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(403));
        }
    }

    // ===== 状态流转 =====

    @Nested
    @DisplayName("PATCH /api/v1/plans/{id}/status — 状态流转")
    class UpdateStatus {

        @Test
        @DisplayName("TODO → IN_PROGRESS → 成功")
        void shouldFlowToInProgress() throws Exception {
            String id = createTestPlan("状态测试");

            PlanStatusRequest req = new PlanStatusRequest();
            req.setStatus("IN_PROGRESS");

            mockMvc.perform(patch("/api/v1/plans/" + id + "/status")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"));
        }

        @Test
        @DisplayName("→ DONE → completedAt 非空")
        void shouldSetCompletedAtWhenDone() throws Exception {
            String id = createTestPlan("完成测试");

            PlanStatusRequest req = new PlanStatusRequest();
            req.setStatus("DONE");

            mockMvc.perform(patch("/api/v1/plans/" + id + "/status")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.status").value("DONE"))
                    .andExpect(jsonPath("$.data.completedAt").exists());
        }
    }

    // ===== 归档与取消 =====

    @Nested
    @DisplayName("归档与取消归档")
    class Archive {

        @Test
        @DisplayName("归档 DONE 计划 → 从看板消失")
        void shouldArchiveDonePlan() throws Exception {
            String id = createTestPlan("归档测试");

            // 先标记完成
            PlanStatusRequest req = new PlanStatusRequest();
            req.setStatus("DONE");
            mockMvc.perform(patch("/api/v1/plans/" + id + "/status")
                    .header("Authorization", "Bearer " + userToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req)));

            // 归档
            mockMvc.perform(patch("/api/v1/plans/" + id + "/archive")
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            // 看板列表不再包含
            mockMvc.perform(get("/api/v1/plans")
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(jsonPath("$.data.length()").value(0));

            // 归档列表包含
            mockMvc.perform(get("/api/v1/plans/archived")
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(jsonPath("$.data.records.length()").value(1));
        }

        @Test
        @DisplayName("非 DONE 状态归档 → 失败")
        void shouldFailArchiveNonDone() throws Exception {
            String id = createTestPlan("未完成归档");

            mockMvc.perform(patch("/api/v1/plans/" + id + "/archive")
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400));
        }

        @Test
        @DisplayName("取消归档 → 恢复 TODO 状态")
        void shouldUnarchive() throws Exception {
            String id = createTestPlan("取消归档测试");

            // 完成 + 归档
            PlanStatusRequest req = new PlanStatusRequest();
            req.setStatus("DONE");
            mockMvc.perform(patch("/api/v1/plans/" + id + "/status")
                    .header("Authorization", "Bearer " + userToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req)));
            mockMvc.perform(patch("/api/v1/plans/" + id + "/archive")
                    .header("Authorization", "Bearer " + userToken));

            // 取消归档
            mockMvc.perform(patch("/api/v1/plans/" + id + "/unarchive")
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.status").value("TODO"))
                    .andExpect(jsonPath("$.data.completedAt").isEmpty());
        }
    }

    // ===== 子任务 =====

    @Nested
    @DisplayName("子任务操作")
    class SubTaskOps {

        @Test
        @DisplayName("添加子任务 → 返回 SubTaskVO")
        void shouldAddSubTask() throws Exception {
            String planId = createTestPlan("子任务测试");

            mockMvc.perform(post("/api/v1/plans/" + planId + "/subtasks")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"title\":\"第1步\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.title").value("第1步"))
                    .andExpect(jsonPath("$.data.isCompleted").value(false));
        }

        @Test
        @DisplayName("勾选子任务 → isCompleted 变为 true")
        void shouldToggleSubTask() throws Exception {
            String planId = createTestPlan("勾选测试");

            String response = mockMvc.perform(post("/api/v1/plans/" + planId + "/subtasks")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"title\":\"测试步骤\"}"))
                    .andReturn().getResponse().getContentAsString();
            String subtaskId = objectMapper.readTree(response).get("data").get("id").asText();

            // 勾选
            mockMvc.perform(patch("/api/v1/subtasks/" + subtaskId + "/toggle")
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.isCompleted").value(true));

            // 取消勾选
            mockMvc.perform(patch("/api/v1/subtasks/" + subtaskId + "/toggle")
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.isCompleted").value(false));
        }
    }
}
```

- [ ] **Step 2: 运行测试**

```bash
cd backend && mvn install -DskipTests && mvn test -pl youshu-web -Dtest="PlanControllerTest"
```

Expected: 所有测试通过（约 16 个用例）

- [ ] **Step 3: 运行全部测试确认无回归**

```bash
cd backend && mvn test -pl youshu-web
```

Expected: 所有已有测试 + 新增 PlanControllerTest 全部通过

- [ ] **Step 4: Commit**

```bash
git add backend/youshu-web/src/test/
git commit -m "test(plan): 添加 PlanController 集成测试（16 用例：CRUD + 状态 + 归档 + 子任务 + 鉴权）"
```

---

### Task 8: 前端 API + Store

**Files:**
- Modify: `frontend/src/api/plan.js`
- Create: `frontend/src/stores/plan.js`

**Interfaces:**
- Produces: `usePlanStore` (Pinia store: groupedPlans, archivedPlans, loading, all action methods)
- Consumes: `api/plan.js` 导出的 HTTP 函数

- [ ] **Step 1: 更新 api/plan.js**

```js
import http from './index'

/**
 * 计划 API
 */
export function getPlans() {
  return http.get('/plans')
}

export function createPlan(data) {
  return http.post('/plans', data)
}

export function updatePlan(id, data) {
  return http.put(`/plans/${id}`, data)
}

export function deletePlan(id) {
  return http.delete(`/plans/${id}`)
}

export function updatePlanStatus(id, status) {
  return http.patch(`/plans/${id}/status`, { status })
}

export function archivePlan(id) {
  return http.patch(`/plans/${id}/archive`)
}

export function archiveAllDone() {
  return http.patch('/plans/archive-all')
}

export function unarchivePlan(id) {
  return http.patch(`/plans/${id}/unarchive`)
}

export function getArchivedPlans(params) {
  return http.get('/plans/archived', { params })
}

export function addSubTask(planId, title) {
  return http.post(`/plans/${planId}/subtasks`, { title })
}

export function toggleSubTask(id) {
  return http.patch(`/subtasks/${id}/toggle`)
}

export function updateSubTask(id, title) {
  return http.put(`/subtasks/${id}`, { title })
}

export function deleteSubTask(id) {
  return http.delete(`/subtasks/${id}`)
}
```

- [ ] **Step 2: 创建 stores/plan.js**

```js
import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import {
  getPlans, createPlan, updatePlan, deletePlan, updatePlanStatus,
  archivePlan, archiveAllDone, unarchivePlan, getArchivedPlans,
  addSubTask, toggleSubTask, updateSubTask, deleteSubTask,
} from '@/api/plan'

export const usePlanStore = defineStore('plan', () => {
  const plans = ref([])
  const archivedPlans = ref([])
  const archivedTotal = ref(0)
  const loading = ref(false)

  // 按重要性分组
  const groupedPlans = computed(() => {
    const groups = { URGENT: [], IMPORTANT: [], NORMAL: [] }
    for (const p of plans.value) {
      const key = p.importance || 'NORMAL'
      if (groups[key]) groups[key].push(p)
    }
    return groups
  })

  async function fetchPlans() {
    loading.value = true
    try {
      const res = await getPlans()
      plans.value = res.data || []
    } finally {
      loading.value = false
    }
  }

  async function addPlan(data) {
    await createPlan(data)
    await fetchPlans()
  }

  async function editPlan(id, data) {
    await updatePlan(id, data)
    await fetchPlans()
  }

  async function removePlan(id) {
    await deletePlan(id)
    await fetchPlans()
  }

  async function changeStatus(id, status) {
    await updatePlanStatus(id, status)
    await fetchPlans()
  }

  async function doArchive(id) {
    await archivePlan(id)
    await fetchPlans()
  }

  async function doArchiveAll() {
    await archiveAllDone()
    await fetchPlans()
  }

  async function doUnarchive(id) {
    await unarchivePlan(id)
    await fetchPlans()
  }

  async function fetchArchived(page = 1, pageSize = 20) {
    const res = await getArchivedPlans({ page, pageSize })
    archivedPlans.value = res.data?.records || []
    archivedTotal.value = res.data?.total || 0
    return res.data
  }

  // 子任务操作（乐观更新）
  async function addSubTaskAction(planId, title) {
    const res = await addSubTask(planId, title)
    await fetchPlans()
    return res.data
  }

  async function toggleSubTaskAction(subtaskId) {
    await toggleSubTask(subtaskId)
    await fetchPlans()
  }

  async function updateSubTaskAction(id, title) {
    await updateSubTask(id, title)
    await fetchPlans()
  }

  async function removeSubTaskAction(id) {
    await deleteSubTask(id)
    await fetchPlans()
  }

  return {
    plans, archivedPlans, archivedTotal, loading, groupedPlans,
    fetchPlans, addPlan, editPlan, removePlan,
    changeStatus, doArchive, doArchiveAll, doUnarchive, fetchArchived,
    addSubTaskAction, toggleSubTaskAction, updateSubTaskAction, removeSubTaskAction,
  }
})
```

- [ ] **Step 3: 验证前端编译**

```bash
cd frontend && npm run build
```

Expected: 构建成功（虽然组件还没写完，但 store 和 api 层无语法错误）

- [ ] **Step 4: Commit**

```bash
git add frontend/src/api/plan.js frontend/src/stores/plan.js
git commit -m "feat(plan): 完善前端 API 层（13 个端点）+ PlanStore（分组+状态管理）"
```

---

### Task 9: 创建 PlanCard 组件

**Files:**
- Create: `frontend/src/components/plan/PlanCard.vue`

**Interfaces:**
- Props: `plan: PlanVO`
- Emits: `status-change(id, status)`, `edit(id)`, `delete(id)`, `archive(id)`, `subtask-add(planId, title)`, `subtask-toggle(subtaskId)`, `subtask-delete(subtaskId)`

- [ ] **Step 1: 创建 PlanCard.vue**

```vue
<script setup>
import { ref } from 'vue'
import dayjs from 'dayjs'

const props = defineProps({
  plan: { type: Object, required: true },
})

const emit = defineEmits([
  'status-change', 'edit', 'delete', 'archive',
  'subtask-add', 'subtask-toggle', 'subtask-delete',
])

const expanded = ref(false)
const newSubTaskTitle = ref('')

function toggleExpand() {
  expanded.value = !expanded.value
}

function handleStatusChange(status) {
  emit('status-change', props.plan.id, status)
}

function handleAddSubTask() {
  const title = newSubTaskTitle.value.trim()
  if (!title) return
  emit('subtask-add', props.plan.id, title)
  newSubTaskTitle.value = ''
}

const isDone = () => props.plan.status === 'DONE'

const progressPercent = () => {
  const subs = props.plan.subtasks || []
  if (subs.length === 0) return 0
  return Math.round((subs.filter(s => s.isCompleted).length / subs.length) * 100)
}

const progressText = () => {
  const subs = props.plan.subtasks || []
  return `${subs.filter(s => s.isCompleted).length}/${subs.length}`
}

const deadlineText = () => {
  if (!props.plan.deadline) return ''
  return dayjs(props.plan.deadline).format('MM-DD HH:mm')
}

const overdueClass = () => {
  if (props.plan.isOverdue) return 'border-l-4 border-red-500'
  return ''
}

const statusTagType = () => {
  switch (props.plan.status) {
    case 'TODO': return 'info'
    case 'IN_PROGRESS': return 'warning'
    case 'DONE': return 'success'
    default: return 'info'
  }
}

const statusLabel = () => {
  switch (props.plan.status) {
    case 'TODO': return '待开始'
    case 'IN_PROGRESS': return '进行中'
    case 'DONE': return '已完成'
    default: return props.plan.status
  }
}
</script>

<template>
  <div
    :class="['plan-card bg-white rounded-lg shadow-sm p-3 cursor-pointer transition-all hover:shadow-md hover:-translate-y-0.5', overdueClass(), { 'opacity-70 bg-gray-50': isDone() }]"
    @click="toggleExpand"
  >
    <!-- 收起状态 -->
    <div class="flex items-center justify-between">
      <div class="flex-1 min-w-0">
        <span :class="['text-sm font-medium', { 'line-through text-gray-400': isDone() }]">
          {{ plan.title }}
        </span>
        <div class="flex items-center gap-2 mt-1 text-xs text-gray-500">
          <span :class="{ 'text-red-500 font-semibold': plan.isOverdue }">
            {{ plan.isOverdue ? '⚠ 超期 ' : '' }}{{ deadlineText() }}
          </span>
          <el-tag :type="statusTagType()" size="small">{{ statusLabel() }}</el-tag>
        </div>
      </div>
      <div v-if="(plan.subtasks || []).length > 0" class="ml-2 flex items-center gap-1">
        <el-progress
          :percentage="progressPercent()"
          :stroke-width="6"
          :show-text="false"
          style="width: 48px"
        />
        <span class="text-xs text-gray-400">{{ progressText() }}</span>
      </div>
    </div>

    <!-- 展开状态 -->
    <div v-if="expanded" class="mt-3 pt-3 border-t border-gray-100" @click.stop>
      <!-- 描述 -->
      <p v-if="plan.description" class="text-xs text-gray-600 mb-2">{{ plan.description }}</p>

      <!-- 关联课程 + 预计耗时 -->
      <div class="flex gap-4 text-xs text-gray-500 mb-2">
        <span v-if="plan.courseName">📘 {{ plan.courseName }}</span>
        <span v-if="plan.estimatedHours">⏱ {{ plan.estimatedHours }}h</span>
      </div>

      <!-- 子任务列表 -->
      <div v-if="(plan.subtasks || []).length > 0" class="space-y-1 mb-2">
        <div
          v-for="st in plan.subtasks"
          :key="st.id"
          class="flex items-center gap-2 text-xs"
        >
          <input
            type="checkbox"
            :checked="st.isCompleted"
            class="w-3.5 h-3.5 rounded"
            @click.stop="emit('subtask-toggle', st.id)"
          />
          <span :class="{ 'line-through text-gray-400': st.isCompleted }">{{ st.title }}</span>
          <button
            class="ml-auto text-gray-400 hover:text-red-500 text-xs"
            @click.stop="emit('subtask-delete', st.id)"
          >×</button>
        </div>
      </div>

      <!-- 内联添加子任务 -->
      <div class="flex gap-1 mb-3" @click.stop>
        <input
          v-model="newSubTaskTitle"
          type="text"
          placeholder="+ 添加子任务，回车提交"
          class="flex-1 text-xs border border-gray-200 rounded px-2 py-1 focus:outline-none focus:border-blue-400"
          @keyup.enter="handleAddSubTask"
        />
      </div>

      <!-- 操作按钮 -->
      <div class="flex items-center justify-between">
        <el-dropdown @command="handleStatusChange">
          <el-button size="small" type="info" plain>
            {{ statusLabel() }} <el-icon class="el-icon--right"><ArrowDown /></el-icon>
          </el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="TODO">待开始</el-dropdown-item>
              <el-dropdown-item command="IN_PROGRESS">进行中</el-dropdown-item>
              <el-dropdown-item command="DONE">已完成</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>

        <div class="flex gap-1">
          <el-button size="small" text @click.stop="emit('edit', plan.id)">编辑</el-button>
          <el-button
            v-if="isDone()"
            size="small"
            text
            type="success"
            @click.stop="emit('archive', plan.id)"
          >归档</el-button>
          <el-button size="small" text type="danger" @click.stop="emit('delete', plan.id)">删除</el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.plan-card {
  margin-bottom: 8px;
}
</style>
```

- [ ] **Step 2: 验证编译**

```bash
cd frontend && npm run build
```

Expected: BUILD SUCCESS（但还有其他组件未完成，可能有 import 错误，等全部组件完成后再一起验证）

- [ ] **Step 3: Commit**

```bash
git add frontend/src/components/plan/
git commit -m "feat(plan): 创建 PlanCard 组件（展开/收起 + 子任务列表 + 状态流转 + 进度条）"
```

---

### Task 10: 创建 KanbanColumn + KanbanBoard 组件

**Files:**
- Create: `frontend/src/components/plan/KanbanColumn.vue`
- Create: `frontend/src/components/plan/KanbanBoard.vue`

**Interfaces:**
- KanbanColumn Props: `title: String`, `icon: String`, `colorClass: String`, `plans: Array`, `emptyText: String`
- KanbanColumn Emits: `status-change`, `edit`, `delete`, `archive`, `archive-all`, `subtask-add`, `subtask-toggle`, `subtask-delete`
- KanbanBoard Props: none (从 PlanStore 读取)
- KanbanBoard Emits: 透传所有事件

- [ ] **Step 1: 创建 KanbanColumn.vue**

```vue
<script setup>
import PlanCard from './PlanCard.vue'

const props = defineProps({
  title: { type: String, required: true },
  icon: { type: String, required: true },
  colorClass: { type: String, default: '' },
  plans: { type: Array, default: () => [] },
  emptyText: { type: String, default: '此列暂无任务' },
})

const emit = defineEmits([
  'status-change', 'edit', 'delete', 'archive', 'archive-all',
  'subtask-add', 'subtask-toggle', 'subtask-delete',
])

const activePlans = () => props.plans.filter(p => p.status !== 'DONE')
const donePlans = () => props.plans.filter(p => p.status === 'DONE')
</script>

<template>
  <div class="kanban-column flex flex-col bg-gray-50 rounded-lg p-3">
    <!-- 列头 -->
    <div class="flex items-center justify-between mb-3 px-1">
      <div class="flex items-center gap-2">
        <span class="text-lg">{{ icon }}</span>
        <span :class="['font-semibold text-sm', colorClass]">{{ title }}</span>
        <el-badge :value="activePlans().length" type="info" />
      </div>
    </div>

    <!-- 活跃计划 -->
    <div class="flex-1 overflow-y-auto min-h-0">
      <PlanCard
        v-for="plan in activePlans()"
        :key="plan.id"
        :plan="plan"
        @status-change="(id, s) => emit('status-change', id, s)"
        @edit="(id) => emit('edit', id)"
        @delete="(id) => emit('delete', id)"
        @archive="(id) => emit('archive', id)"
        @subtask-add="(pid, t) => emit('subtask-add', pid, t)"
        @subtask-toggle="(sid) => emit('subtask-toggle', sid)"
        @subtask-delete="(sid) => emit('subtask-delete', sid)"
      />

      <!-- 空状态 -->
      <div v-if="activePlans().length === 0 && donePlans().length === 0" class="text-center py-10">
        <p class="text-gray-400 text-sm">{{ emptyText }}</p>
      </div>
    </div>

    <!-- DONE 折叠区 -->
    <div v-if="donePlans().length > 0" class="mt-3 pt-3 border-t border-gray-200">
      <div class="flex items-center justify-between mb-2 px-1">
        <span class="text-xs text-gray-400">已完成 · {{ donePlans().length }}</span>
        <el-button size="small" text type="success" @click="emit('archive-all')">
          全部归档
        </el-button>
      </div>
      <PlanCard
        v-for="plan in donePlans()"
        :key="plan.id"
        :plan="plan"
        @status-change="(id, s) => emit('status-change', id, s)"
        @edit="(id) => emit('edit', id)"
        @delete="(id) => emit('delete', id)"
        @archive="(id) => emit('archive', id)"
        @subtask-add="(pid, t) => emit('subtask-add', pid, t)"
        @subtask-toggle="(sid) => emit('subtask-toggle', sid)"
        @subtask-delete="(sid) => emit('subtask-delete', sid)"
      />
    </div>
  </div>
</template>

<style scoped>
.kanban-column {
  max-height: calc(100vh - 180px);
}
</style>
```

- [ ] **Step 2: 创建 KanbanBoard.vue**

```vue
<script setup>
import { usePlanStore } from '@/stores/plan'
import KanbanColumn from './KanbanColumn.vue'

const planStore = usePlanStore()

const emit = defineEmits([
  'status-change', 'edit', 'delete', 'archive', 'archive-all',
  'subtask-add', 'subtask-toggle', 'subtask-delete',
])
</script>

<template>
  <div class="kanban-board grid grid-cols-3 gap-4">
    <KanbanColumn
      title="特别重要"
      icon="🔴"
      color-class="text-red-600"
      :plans="planStore.groupedPlans.URGENT"
      empty-text="暂无特别重要任务"
      v-bind="$attrs"
      @status-change="(id, s) => emit('status-change', id, s)"
      @edit="(id) => emit('edit', id)"
      @delete="(id) => emit('delete', id)"
      @archive="(id) => emit('archive', id)"
      @archive-all="emit('archive-all')"
      @subtask-add="(pid, t) => emit('subtask-add', pid, t)"
      @subtask-toggle="(sid) => emit('subtask-toggle', sid)"
      @subtask-delete="(sid) => emit('subtask-delete', sid)"
    />
    <KanbanColumn
      title="重要"
      icon="🟡"
      color-class="text-yellow-600"
      :plans="planStore.groupedPlans.IMPORTANT"
      empty-text="暂无重要任务"
      @status-change="(id, s) => emit('status-change', id, s)"
      @edit="(id) => emit('edit', id)"
      @delete="(id) => emit('delete', id)"
      @archive="(id) => emit('archive', id)"
      @archive-all="emit('archive-all')"
      @subtask-add="(pid, t) => emit('subtask-add', pid, t)"
      @subtask-toggle="(sid) => emit('subtask-toggle', sid)"
      @subtask-delete="(sid) => emit('subtask-delete', sid)"
    />
    <KanbanColumn
      title="普通"
      icon="⚪"
      color-class="text-gray-500"
      :plans="planStore.groupedPlans.NORMAL"
      empty-text="暂无普通任务"
      @status-change="(id, s) => emit('status-change', id, s)"
      @edit="(id) => emit('edit', id)"
      @delete="(id) => emit('delete', id)"
      @archive="(id) => emit('archive', id)"
      @archive-all="emit('archive-all')"
      @subtask-add="(pid, t) => emit('subtask-add', pid, t)"
      @subtask-toggle="(sid) => emit('subtask-toggle', sid)"
      @subtask-delete="(sid) => emit('subtask-delete', sid)"
    />
  </div>
</template>

<style scoped>
.kanban-board {
  min-height: calc(100vh - 200px);
}
</style>
```

- [ ] **Step 3: Commit**

```bash
git add frontend/src/components/plan/KanbanColumn.vue frontend/src/components/plan/KanbanBoard.vue
git commit -m "feat(plan): 创建 KanbanColumn + KanbanBoard 三列看板组件"
```

---

### Task 11: 创建 PlanEditDialog 组件

**Files:**
- Create: `frontend/src/components/plan/PlanEditDialog.vue`

**Interfaces:**
- Props: `visible: Boolean`, `plan: PlanVO | null` (null = 创建模式)
- Emits: `close`, `save`

- [ ] **Step 1: 创建 PlanEditDialog.vue**

```vue
<script setup>
import { ref, watch, computed } from 'vue'

const props = defineProps({
  visible: { type: Boolean, default: false },
  plan: { type: Object, default: null },
})

const emit = defineEmits(['close', 'save'])

const isEdit = computed(() => !!props.plan)

const form = ref({
  title: '',
  description: '',
  deadline: '',
  importance: 'NORMAL',
  courseId: null,
  relationType: null,
  estimatedHours: null,
})

const subtasks = ref([])
const newStTitle = ref('')

function resetForm() {
  form.value = { title: '', description: '', deadline: '', importance: 'NORMAL', courseId: null, relationType: null, estimatedHours: null }
  subtasks.value = []
  newStTitle.value = ''
}

watch(() => props.visible, (val) => {
  if (val) {
    if (props.plan) {
      form.value = {
        title: props.plan.title || '',
        description: props.plan.description || '',
        deadline: props.plan.deadline || '',
        importance: props.plan.importance || 'NORMAL',
        courseId: props.plan.courseId || null,
        relationType: props.plan.relationType || null,
        estimatedHours: props.plan.estimatedHours || null,
      }
      subtasks.value = (props.plan.subtasks || []).map(s => ({ title: s.title }))
    } else {
      resetForm()
    }
  }
})

function addSubTask() {
  const title = newStTitle.value.trim()
  if (!title) return
  subtasks.value.push({ title })
  newStTitle.value = ''
}

function removeSubTask(index) {
  subtasks.value.splice(index, 1)
}

function handleSubmit() {
  if (!form.value.title.trim()) return

  const data = {
    ...form.value,
    deadline: form.value.deadline ? new Date(form.value.deadline).toISOString() : null,
    subtasks: subtasks.value,
  }

  emit('save', data)
  emit('close')
}
</script>

<template>
  <el-dialog
    :model-value="visible"
    :title="isEdit ? '编辑计划' : '新建计划'"
    width="520px"
    @close="emit('close')"
  >
    <el-form :model="form" label-width="80px" size="default">
      <el-form-item label="标题" required>
        <el-input v-model="form.title" placeholder="输入计划标题" maxlength="200" />
      </el-form-item>

      <el-form-item label="截止日期" required>
        <el-date-picker
          v-model="form.deadline"
          type="datetime"
          placeholder="选择截止日期"
          style="width: 100%"
        />
      </el-form-item>

      <el-form-item label="重要性">
        <div class="importance-selector flex gap-2">
          <el-button
            v-for="opt in [{ v: 'URGENT', l: '🔴 特别重要' }, { v: 'IMPORTANT', l: '🟡 重要' }, { v: 'NORMAL', l: '⚪ 普通' }]"
            :key="opt.v"
            :type="form.importance === opt.v ? 'primary' : 'default'"
            :plain="form.importance !== opt.v"
            size="small"
            @click="form.importance = opt.v"
          >
            {{ opt.l }}
          </el-button>
        </div>
      </el-form-item>

      <el-form-item label="关联课程">
        <el-select v-model="form.courseId" placeholder="选择课程（可选）" clearable style="width: 100%">
          <!-- 课程列表由父组件传入或 Store 获取 -->
        </el-select>
      </el-form-item>

      <el-form-item v-if="form.courseId" label="关联类型">
        <el-select v-model="form.relationType" placeholder="选择类型" clearable style="width: 100%">
          <el-option label="作业" value="HOMEWORK" />
          <el-option label="考试" value="EXAM" />
          <el-option label="项目" value="PROJECT" />
          <el-option label="其他" value="OTHER" />
        </el-select>
      </el-form-item>

      <el-form-item label="预计耗时">
        <el-input-number v-model="form.estimatedHours" :min="0" :step="0.5" placeholder="小时" style="width: 100%" />
      </el-form-item>

      <el-form-item label="描述">
        <el-input v-model="form.description" type="textarea" :rows="3" placeholder="详细描述（选填）" maxlength="2000" show-word-limit />
      </el-form-item>

      <el-form-item label="子任务">
        <div class="w-full">
          <div v-for="(st, i) in subtasks" :key="i" class="flex items-center gap-2 mb-2">
            <span class="text-sm text-gray-500 flex-1">{{ st.title }}</span>
            <el-button size="small" text type="danger" @click="removeSubTask(i)">删除</el-button>
          </div>
          <div class="flex gap-2">
            <el-input
              v-model="newStTitle"
              size="small"
              placeholder="添加子任务"
              maxlength="200"
              @keyup.enter="addSubTask"
            />
            <el-button size="small" @click="addSubTask">添加</el-button>
          </div>
        </div>
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="emit('close')">取消</el-button>
      <el-button type="primary" :disabled="!form.title.trim()" @click="handleSubmit">
        {{ isEdit ? '保存' : '创建' }}
      </el-button>
    </template>
  </el-dialog>
</template>
```

- [ ] **Step 2: Commit**

```bash
git add frontend/src/components/plan/PlanEditDialog.vue
git commit -m "feat(plan): 创建 PlanEditDialog 组件（完整表单 + 子任务编辑）"
```

---

### Task 12: 创建 ArchiveDrawer 组件

**Files:**
- Create: `frontend/src/components/plan/ArchiveDrawer.vue`

**Interfaces:**
- Props: `visible: Boolean`
- Emits: `close`, `unarchive(id)`
- Consumes: `usePlanStore().fetchArchived()`

- [ ] **Step 1: 创建 ArchiveDrawer.vue**

```vue
<script setup>
import { ref, watch } from 'vue'
import { usePlanStore } from '@/stores/plan'
import dayjs from 'dayjs'

const props = defineProps({
  visible: { type: Boolean, default: false },
})

const emit = defineEmits(['close', 'unarchive'])

const planStore = usePlanStore()
const page = ref(1)

watch(() => props.visible, (val) => {
  if (val) {
    page.value = 1
    planStore.fetchArchived(1)
  }
})

function loadMore() {
  page.value++
  planStore.fetchArchived(page.value)
}

function handleUnarchive(id) {
  planStore.doUnarchive(id).then(() => {
    page.value = 1
    planStore.fetchArchived(1)
  })
}
</script>

<template>
  <el-drawer
    :model-value="visible"
    title="📦 已归档计划"
    size="400px"
    @close="emit('close')"
  >
    <div v-if="planStore.archivedPlans.length === 0 && !planStore.loading" class="text-center py-20">
      <p class="text-gray-400">暂无归档任务</p>
    </div>

    <div v-for="plan in planStore.archivedPlans" :key="plan.id" class="bg-gray-50 rounded-lg p-3 mb-3">
      <div class="flex items-center justify-between">
        <div class="flex-1 min-w-0">
          <p class="text-sm font-medium truncate">{{ plan.title }}</p>
          <p class="text-xs text-gray-400 mt-1">
            {{ plan.completedAt ? '完成于 ' + dayjs(plan.completedAt).format('YYYY-MM-DD HH:mm') : '' }}
          </p>
        </div>
        <el-button size="small" text type="primary" @click="handleUnarchive(plan.id)">
          恢复到看板
        </el-button>
      </div>
    </div>

    <div v-if="planStore.archivedTotal > planStore.archivedPlans.length" class="text-center mt-4">
      <el-button text @click="loadMore">加载更多</el-button>
    </div>
  </el-drawer>
</template>
```

- [ ] **Step 2: Commit**

```bash
git add frontend/src/components/plan/ArchiveDrawer.vue
git commit -m "feat(plan): 创建 ArchiveDrawer 归档抽屉组件"
```

---

### Task 13: 重构 Plan.vue 页面

**Files:**
- Modify: `frontend/src/views/Plan.vue`

**Interfaces:**
- Consumes: `usePlanStore`, `KanbanBoard`, `PlanEditDialog`, `ArchiveDrawer`

- [ ] **Step 1: 重写 Plan.vue**

```vue
<script setup>
import { ref, onMounted } from 'vue'
import { usePlanStore } from '@/stores/plan'
import { ElMessage, ElMessageBox } from 'element-plus'
import KanbanBoard from '@/components/plan/KanbanBoard.vue'
import PlanEditDialog from '@/components/plan/PlanEditDialog.vue'
import ArchiveDrawer from '@/components/plan/ArchiveDrawer.vue'

const planStore = usePlanStore()

// 弹窗状态
const editVisible = ref(false)
const editingPlan = ref(null)
const archiveVisible = ref(false)

onMounted(() => {
  planStore.fetchPlans()
})

// 新建
function handleCreate() {
  editingPlan.value = null
  editVisible.value = true
}

// 编辑
function handleEdit(id) {
  const plan = planStore.plans.find(p => p.id === id)
  if (plan) {
    editingPlan.value = plan
    editVisible.value = true
  }
}

// 保存
async function handleSave(data) {
  try {
    if (editingPlan.value) {
      await planStore.editPlan(editingPlan.value.id, data)
      ElMessage.success('计划更新成功')
    } else {
      await planStore.addPlan(data)
      ElMessage.success('计划创建成功')
    }
  } catch {
    ElMessage.error('操作失败')
  }
}

// 删除
async function handleDelete(id) {
  try {
    await ElMessageBox.confirm('确定删除该计划？子任务将一并删除。', '确认删除', { type: 'warning' })
    await planStore.removePlan(id)
    ElMessage.success('已删除')
  } catch {
    // 取消
  }
}

// 状态变更
async function handleStatusChange(id, status) {
  await planStore.changeStatus(id, status)
}

// 归档
async function handleArchive(id) {
  try {
    await planStore.doArchive(id)
    ElMessage.success('已归档')
  } catch {
    ElMessage.error('归档失败')
  }
}

// 一键归档
async function handleArchiveAll() {
  try {
    await planStore.doArchiveAll()
    ElMessage.success('已完成任务已全部归档')
  } catch {
    ElMessage.error('操作失败')
  }
}

// 子任务操作
async function handleSubTaskAdd(planId, title) {
  await planStore.addSubTaskAction(planId, title)
}

async function handleSubTaskToggle(subtaskId) {
  await planStore.toggleSubTaskAction(subtaskId)
}

async function handleSubTaskDelete(subtaskId) {
  await planStore.removeSubTaskAction(subtaskId)
}
</script>

<template>
  <div class="plan-page">
    <!-- 顶部工具栏 -->
    <div class="flex items-center justify-between mb-6">
      <h2 class="text-2xl font-semibold">📋 计划看板</h2>
      <div class="flex gap-3">
        <el-button @click="archiveVisible = true">📦 归档记录</el-button>
        <el-button type="primary" @click="handleCreate">新建计划</el-button>
      </div>
    </div>

    <!-- 看板 -->
    <KanbanBoard
      @status-change="handleStatusChange"
      @edit="handleEdit"
      @delete="handleDelete"
      @archive="handleArchive"
      @archive-all="handleArchiveAll"
      @subtask-add="handleSubTaskAdd"
      @subtask-toggle="handleSubTaskToggle"
      @subtask-delete="handleSubTaskDelete"
    />

    <!-- 创建/编辑弹窗 -->
    <PlanEditDialog
      :visible="editVisible"
      :plan="editingPlan"
      @close="editVisible = false"
      @save="handleSave"
    />

    <!-- 归档抽屉 -->
    <ArchiveDrawer
      :visible="archiveVisible"
      @close="archiveVisible = false"
    />
  </div>
</template>

<style scoped>
.plan-page {
  min-height: calc(100vh - 120px);
}
</style>
```

- [ ] **Step 2: 验证前端编译 + 启动**

```bash
cd frontend && npm run build
```

Expected: BUILD SUCCESS，无 lint/compile 错误

- [ ] **Step 3: 手动验证流程**

启动后端 + 前端：
```bash
# Terminal 1
cd backend && mvn spring-boot:run

# Terminal 2
cd frontend && npm run dev
```

浏览器验证：
1. 登录 → 导航到计划看板
2. 新建计划 → 查看三列看板正确显示
3. 卡片展开 → 添加子任务 → 勾选
4. 状态流转 TODO → IN_PROGRESS → DONE
5. 归档 → 确认在看板消失
6. 打开归档抽屉 → 取消归档 → 恢复到看板
7. 删除计划 → 确认消失

- [ ] **Step 4: 最终 Commit**

```bash
git add frontend/src/views/Plan.vue
git commit -m "feat(plan): 重构 Plan.vue 页面 — 集成看板 + 弹窗 + 归档抽屉"
```
