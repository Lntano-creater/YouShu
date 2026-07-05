# 课程表模块 — 实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 实现有数 (YouShu) Phase 1.3 课程表模块，包括后端 Course CRUD API + PeriodSetting 管理 API + 前端 7 天网格视图 + 列表视图 + 编辑弹窗 + 节次设置面板。

**Architecture:** 后端新建 `youshu-course` Maven 模块，提供 2 个 Controller（Course + PeriodSetting），遵循现有 MyBatis-Plus + JWT 鉴权模式。前端在 Course.vue 中组装网格/列表/弹窗/节次 4 个子组件，通过 Pinia `useCourseStore` 管理状态。

**Tech Stack:** Java 17, Spring Boot 3.3.5, MyBatis-Plus 3.5.7, JUnit 5 + MockMvc + H2, Vue 3, Element Plus

## Global Constraints

- userId 从 `UserContext.getUserId()` 解析，不从前端参数取
- 所有 Service 层查询必须带 `.eq(Course::getUserId, userId)` 过滤
- API 统一前缀 `/api/v1/`，响应 `Result<T> { code, message, data }`
- 密码 bcrypt 加密（课程模块不需要，但遵循项目现有模式）
- 提交格式 `feat(course): <subject>`
- `day_of_week` 在 Entity 中存为 String（JSON 数组字符串如 "[1,3,5]"），在 DTO 中映射为 `List<Integer>`
- 后端优先：先写接口（Knife4j 可调试），再写前端页面

---

### Task 1: 创建 youshu-course Maven 模块骨架

**Files:**
- Create: `backend/youshu-course/pom.xml`
- Create: `backend/youshu-course/src/main/java/com/youshu/course/` (空目录结构)

**Interfaces:**
- Produces: `com.youshu:youshu-course` artifact，供后续 Task 使用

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

    <artifactId>youshu-course</artifactId>
    <name>youshu-course</name>
    <description>课程领域 — 课程 CRUD、节次设置管理</description>

    <dependencies>
        <dependency>
            <groupId>com.youshu</groupId>
            <artifactId>youshu-security</artifactId>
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

- [ ] **Step 2: 创建包目录结构**

```bash
mkdir -p backend/youshu-course/src/main/java/com/youshu/course/{controller,service/impl,mapper,entity,model/dto}
mkdir -p backend/youshu-course/src/main/resources
mkdir -p backend/youshu-course/src/test/java/com/youshu/course
```

- [ ] **Step 3: 验证模块编译**

```bash
cd backend && mvn compile -pl youshu-course -am -q
```
Expected: BUILD SUCCESS

- [ ] **Step 4: 提交**

```bash
git add backend/youshu-course/
git commit -m "feat(course): 创建 youshu-course Maven 模块骨架"
```

---

### Task 2: 创建 Course 和 PeriodSetting 实体 + Mapper

**Files:**
- Create: `backend/youshu-course/src/main/java/com/youshu/course/entity/Course.java`
- Create: `backend/youshu-course/src/main/java/com/youshu/course/entity/PeriodSetting.java`
- Create: `backend/youshu-course/src/main/java/com/youshu/course/mapper/CourseMapper.java`
- Create: `backend/youshu-course/src/main/java/com/youshu/course/mapper/PeriodSettingMapper.java`

**Interfaces:**
- Produces: `Course` entity（字段与 V1__init_schema.sql 一致）, `PeriodSetting` entity
- Produces: `CourseMapper extends BaseMapper<Course>`, `PeriodSettingMapper extends BaseMapper<PeriodSetting>`

- [ ] **Step 1: 创建 Course 实体**

`backend/youshu-course/src/main/java/com/youshu/course/entity/Course.java`:
```java
package com.youshu.course.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 课程实体
 */
@Data
@TableName("course")
public class Course {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属用户 */
    private Long userId;

    /** 课程名称 */
    private String name;

    /** 教师 */
    private String teacher;

    /** 上课地点 */
    private String location;

    /** 上课周几，JSON 数组字符串如 "[1,3,5]" */
    private String dayOfWeek;

    /** 起始节次 */
    private Integer periodStart;

    /** 结束节次 */
    private Integer periodEnd;

    /** 起始周 */
    private Integer weekStart;

    /** 结束周 */
    private Integer weekEnd;

    /** 每周/单周/双周：ALL/ODD/EVEN */
    private String weekType;

    /** 颜色标签 hex */
    private String color;

    /** 必修/选修/公选 */
    private String courseType;

    /** 学期 */
    private String semester;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;
}
```

- [ ] **Step 2: 创建 PeriodSetting 实体**

`backend/youshu-course/src/main/java/com/youshu/course/entity/PeriodSetting.java`:
```java
package com.youshu.course.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalTime;

/**
 * 节次设置实体
 */
@Data
@TableName("period_setting")
public class PeriodSetting {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属用户 */
    private Long userId;

    /** 学期 */
    private String semester;

    /** 节次编号 */
    private Integer periodNumber;

    /** 开始时间 */
    private LocalTime startTime;

    /** 结束时间 */
    private LocalTime endTime;

    /** 标签 */
    private String label;
}
```

- [ ] **Step 3: 创建 Mapper 接口**

`backend/youshu-course/src/main/java/com/youshu/course/mapper/CourseMapper.java`:
```java
package com.youshu.course.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.youshu.course.entity.Course;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CourseMapper extends BaseMapper<Course> {
}
```

`backend/youshu-course/src/main/java/com/youshu/course/mapper/PeriodSettingMapper.java`:
```java
package com.youshu.course.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.youshu.course.entity.PeriodSetting;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PeriodSettingMapper extends BaseMapper<PeriodSetting> {
}
```

- [ ] **Step 4: 验证编译**

```bash
cd backend && mvn compile -pl youshu-course -am -q
```
Expected: BUILD SUCCESS

- [ ] **Step 5: 提交**

```bash
git add backend/youshu-course/src/main/java/com/youshu/course/entity/ backend/youshu-course/src/main/java/com/youshu/course/mapper/
git commit -m "feat(course): 添加 Course、PeriodSetting 实体和 Mapper"
```

---

### Task 3: 创建课程 DTO 类

**Files:**
- Create: `backend/youshu-course/src/main/java/com/youshu/course/model/dto/CourseRequest.java`
- Create: `backend/youshu-course/src/main/java/com/youshu/course/model/dto/CourseVO.java`
- Create: `backend/youshu-course/src/main/java/com/youshu/course/model/dto/BatchDeleteRequest.java`
- Create: `backend/youshu-course/src/main/java/com/youshu/course/model/dto/PeriodSettingDTO.java`
- Create: `backend/youshu-course/src/main/java/com/youshu/course/model/dto/PeriodSettingBatchUpdateRequest.java`

**Interfaces:**
- Consumes: `Course` entity (Task 2)
- Produces: DTO 类供 Service 和 Controller 使用

- [ ] **Step 1: 创建 CourseRequest**

`backend/youshu-course/src/main/java/com/youshu/course/model/dto/CourseRequest.java`:
```java
package com.youshu.course.model.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 新增/编辑课程请求体
 */
@Data
public class CourseRequest {

    @NotBlank(message = "课程名称不能为空")
    @Size(max = 100, message = "课程名称不能超过 100 字")
    private String name;

    @Size(max = 50, message = "教师名不能超过 50 字")
    private String teacher;

    @Size(max = 100, message = "地点不能超过 100 字")
    private String location;

    @NotEmpty(message = "请选择上课周几")
    private List<Integer> dayOfWeek;

    @NotNull(message = "请选择起始节次")
    @Min(value = 1, message = "起始节次最小为 1")
    @Max(value = 12, message = "起始节次最大为 12")
    private Integer periodStart;

    @NotNull(message = "请选择结束节次")
    @Min(value = 1, message = "结束节次最小为 1")
    @Max(value = 12, message = "结束节次最大为 12")
    private Integer periodEnd;

    @NotNull(message = "请填写起始周")
    @Min(value = 1, message = "起始周最小为 1")
    @Max(value = 20, message = "起始周最大为 20")
    private Integer weekStart;

    @NotNull(message = "请填写结束周")
    @Min(value = 1, message = "结束周最小为 1")
    @Max(value = 20, message = "结束周最大为 20")
    private Integer weekEnd;

    @NotBlank(message = "请选择单双周类型")
    private String weekType;

    private String color;

    private String courseType;

    @NotBlank(message = "学期不能为空")
    private String semester;

    @Size(max = 200, message = "备注不能超过 200 字")
    private String remark;
}
```

- [ ] **Step 2: 创建 CourseVO**

`backend/youshu-course/src/main/java/com/youshu/course/model/dto/CourseVO.java`:
```java
package com.youshu.course.model.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 课程返回视图
 */
@Data
@Builder
public class CourseVO {

    private Long id;
    private Long userId;
    private String name;
    private String teacher;
    private String location;
    private List<Integer> dayOfWeek;
    private Integer periodStart;
    private Integer periodEnd;
    private Integer weekStart;
    private Integer weekEnd;
    private String weekType;
    private String color;
    private String courseType;
    private String semester;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** 冲突课程列表（创建/编辑时如有时间冲突则填充） */
    private List<CourseVO> conflicts;
}
```

- [ ] **Step 3: 创建 BatchDeleteRequest**

`backend/youshu-course/src/main/java/com/youshu/course/model/dto/BatchDeleteRequest.java`:
```java
package com.youshu.course.model.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 批量删除请求
 */
@Data
public class BatchDeleteRequest {

    @NotEmpty(message = "请选择要删除的课程")
    private List<Long> ids;
}
```

- [ ] **Step 4: 创建 PeriodSettingDTO**

`backend/youshu-course/src/main/java/com/youshu/course/model/dto/PeriodSettingDTO.java`:
```java
package com.youshu.course.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalTime;

/**
 * 单条节次设置
 */
@Data
public class PeriodSettingDTO {

    @NotNull(message = "节次编号不能为空")
    private Integer periodNumber;

    @NotNull(message = "开始时间不能为空")
    private LocalTime startTime;

    @NotNull(message = "结束时间不能为空")
    private LocalTime endTime;

    private String label;
}
```

- [ ] **Step 5: 创建 PeriodSettingBatchUpdateRequest**

`backend/youshu-course/src/main/java/com/youshu/course/model/dto/PeriodSettingBatchUpdateRequest.java`:
```java
package com.youshu.course.model.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 批量更新节次请求
 */
@Data
public class PeriodSettingBatchUpdateRequest {

    @NotBlank(message = "学期不能为空")
    private String semester;

    @NotEmpty(message = "节次列表不能为空")
    @Valid
    private List<PeriodSettingDTO> periods;
}
```

- [ ] **Step 6: 验证编译**

```bash
cd backend && mvn compile -pl youshu-course -am -q
```
Expected: BUILD SUCCESS

- [ ] **Step 7: 提交**

```bash
git add backend/youshu-course/src/main/java/com/youshu/course/model/
git commit -m "feat(course): 添加课程相关 DTO（CourseRequest, CourseVO, PeriodSettingDTO 等）"
```

---

### Task 4: 实现 CourseService

**Files:**
- Create: `backend/youshu-course/src/main/java/com/youshu/course/service/CourseService.java`
- Create: `backend/youshu-course/src/main/java/com/youshu/course/service/impl/CourseServiceImpl.java`

**Interfaces:**
- Consumes: `CourseMapper` (Task 2), DTOs (Task 3), `UserContext` (existing)
- Produces: `CourseService` 接口 + 实现，提供 CRUD + 冲突检测 + 今日课程

- [ ] **Step 1: 创建 CourseService 接口**

`backend/youshu-course/src/main/java/com/youshu/course/service/CourseService.java`:
```java
package com.youshu.course.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.youshu.course.model.dto.CourseRequest;
import com.youshu.course.model.dto.CourseVO;

import java.util.List;

/**
 * 课程服务接口
 */
public interface CourseService {

    /** 分页查询当前用户课程 */
    Page<CourseVO> listCourses(String semester, String keyword, int page, int pageSize);

    /** 查询单条课程 */
    CourseVO getCourse(Long id);

    /** 新增课程 */
    CourseVO createCourse(CourseRequest request);

    /** 更新课程 */
    CourseVO updateCourse(Long id, CourseRequest request);

    /** 删除课程 */
    void deleteCourse(Long id);

    /** 批量删除 */
    void batchDelete(List<Long> ids);

    /** 今日课程 */
    List<CourseVO> getTodayCourses();
}
```

- [ ] **Step 2: 创建 CourseServiceImpl**

`backend/youshu-course/src/main/java/com/youshu/course/service/impl/CourseServiceImpl.java`:
```java
package com.youshu.course.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.plugins.pagination.PageDTO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.youshu.common.exception.BusinessException;
import com.youshu.course.entity.Course;
import com.youshu.course.mapper.CourseMapper;
import com.youshu.course.model.dto.CourseRequest;
import com.youshu.course.model.dto.CourseVO;
import com.youshu.course.service.CourseService;
import com.youshu.security.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 课程服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CourseServiceImpl implements CourseService {

    private final CourseMapper courseMapper;
    private final ObjectMapper objectMapper;

    @Override
    public Page<CourseVO> listCourses(String semester, String keyword, int page, int pageSize) {
        Long userId = UserContext.getUserId();
        LambdaQueryWrapper<Course> wrapper = new LambdaQueryWrapper<Course>()
                .eq(Course::getUserId, userId)
                .eq(Course::getSemester, semester)
                .orderByDesc(Course::getCreatedAt);

        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w
                    .like(Course::getName, keyword)
                    .or()
                    .like(Course::getTeacher, keyword));
        }

        Page<Course> result = courseMapper.selectPage(PageDTO.of(page, pageSize), wrapper);
        List<CourseVO> vos = result.getRecords().stream()
                .map(this::toVO)
                .collect(Collectors.toList());

        Page<CourseVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        voPage.setRecords(vos);
        return voPage;
    }

    @Override
    public CourseVO getCourse(Long id) {
        Course course = getOwnedCourse(id);
        return toVO(course);
    }

    @Override
    @Transactional
    public CourseVO createCourse(CourseRequest request) {
        Long userId = UserContext.getUserId();

        Course course = new Course();
        course.setUserId(userId);
        fillCourseFromRequest(course, request);
        course.setCreatedAt(LocalDateTime.now());

        courseMapper.insert(course);

        // 冲突检测
        List<CourseVO> conflicts = detectConflicts(course);

        CourseVO vo = toVO(course);
        vo.setConflicts(conflicts);

        log.info("课程创建成功: userId={}, courseId={}, name={}", userId, course.getId(), course.getName());
        return vo;
    }

    @Override
    @Transactional
    public CourseVO updateCourse(Long id, CourseRequest request) {
        Course course = getOwnedCourse(id);
        fillCourseFromRequest(course, request);

        courseMapper.updateById(course);

        List<CourseVO> conflicts = detectConflicts(course);

        CourseVO vo = toVO(course);
        vo.setConflicts(conflicts);

        log.info("课程更新成功: courseId={}, name={}", id, course.getName());
        return vo;
    }

    @Override
    @Transactional
    public void deleteCourse(Long id) {
        getOwnedCourse(id); // 校验归属
        courseMapper.deleteById(id);
        log.info("课程删除成功: courseId={}", id);
    }

    @Override
    @Transactional
    public void batchDelete(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        Long userId = UserContext.getUserId();

        // 只删除属于当前用户的课程
        List<Course> ownedCourses = courseMapper.selectList(
                new LambdaQueryWrapper<Course>()
                        .eq(Course::getUserId, userId)
                        .in(Course::getId, ids)
        );

        if (!ownedCourses.isEmpty()) {
            List<Long> ownedIds = ownedCourses.stream()
                    .map(Course::getId)
                    .collect(Collectors.toList());
            courseMapper.deleteBatchIds(ownedIds);
            log.info("批量删除课程成功: userId={}, count={}", userId, ownedIds.size());
        }
    }

    @Override
    public List<CourseVO> getTodayCourses() {
        Long userId = UserContext.getUserId();
        int todayDayOfWeek = LocalDate.now().getDayOfWeek().getValue(); // 1=Mon, 7=Sun

        List<Course> allCourses = courseMapper.selectList(
                new LambdaQueryWrapper<Course>()
                        .eq(Course::getUserId, userId)
        );

        // 在应用层过滤：今天有课 + 当前周在范围内 + 单双周匹配
        int currentWeek = 1; // TODO: 后续可改进为基于学期起始日期计算
        // 简化实现：根据 dayOfWeek JSON 数组筛选
        return allCourses.stream()
                .filter(c -> isCourseOnDay(c, todayDayOfWeek))
                .filter(c -> isInWeekRange(c, currentWeek))
                .filter(c -> matchesWeekType(c, currentWeek))
                .map(this::toVO)
                .collect(Collectors.toList());
    }

    // ========== 私有方法 ==========

    /** 获取当前用户拥有的课程，否则抛异常 */
    private Course getOwnedCourse(Long id) {
        Long userId = UserContext.getUserId();
        Course course = courseMapper.selectById(id);
        if (course == null) {
            throw new BusinessException(404, "课程不存在");
        }
        if (!course.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权访问该课程");
        }
        return course;
    }

    /** 将 CourseRequest 填入 Course 实体（dayOfWeek List → JSON String） */
    private void fillCourseFromRequest(Course course, CourseRequest request) {
        course.setName(request.getName());
        course.setTeacher(request.getTeacher());
        course.setLocation(request.getLocation());
        try {
            course.setDayOfWeek(objectMapper.writeValueAsString(request.getDayOfWeek()));
        } catch (Exception e) {
            throw new BusinessException("dayOfWeek 序列化失败");
        }
        course.setPeriodStart(request.getPeriodStart());
        course.setPeriodEnd(request.getPeriodEnd());
        course.setWeekStart(request.getWeekStart());
        course.setWeekEnd(request.getWeekEnd());
        course.setWeekType(request.getWeekType());
        course.setColor(StringUtils.hasText(request.getColor()) ? request.getColor() : "#4A90D9");
        course.setCourseType(request.getCourseType());
        course.setSemester(request.getSemester());
        course.setRemark(request.getRemark());
    }

    /** Course 实体 → CourseVO */
    private CourseVO toVO(Course course) {
        List<Integer> dayOfWeekList = parseDayOfWeek(course.getDayOfWeek());
        return CourseVO.builder()
                .id(course.getId())
                .userId(course.getUserId())
                .name(course.getName())
                .teacher(course.getTeacher())
                .location(course.getLocation())
                .dayOfWeek(dayOfWeekList)
                .periodStart(course.getPeriodStart())
                .periodEnd(course.getPeriodEnd())
                .weekStart(course.getWeekStart())
                .weekEnd(course.getWeekEnd())
                .weekType(course.getWeekType())
                .color(course.getColor())
                .courseType(course.getCourseType())
                .semester(course.getSemester())
                .remark(course.getRemark())
                .createdAt(course.getCreatedAt())
                .updatedAt(course.getUpdatedAt())
                .build();
    }

    /** 解析 dayOfWeek JSON 字符串 → List<Integer> */
    private List<Integer> parseDayOfWeek(String json) {
        if (!StringUtils.hasText(json)) {
            return new ArrayList<>();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<Integer>>() {});
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    /** 检测时间冲突 */
    private List<CourseVO> detectConflicts(Course course) {
        Long userId = UserContext.getUserId();
        List<Integer> days = parseDayOfWeek(course.getDayOfWeek());
        String daysJson = course.getDayOfWeek();

        // 找到同 userId + 同学期 + 重叠 dayOfWeek + 重叠节次 + 重叠周数的其他课程
        // 简化实现：查询同用户同学期所有课程，内存过滤
        List<Course> allCourses = courseMapper.selectList(
                new LambdaQueryWrapper<Course>()
                        .eq(Course::getUserId, userId)
                        .eq(Course::getSemester, course.getSemester())
        );

        return allCourses.stream()
                .filter(c -> !c.getId().equals(course.getId())) // 排除自己
                .filter(c -> hasDayOverlap(c, days))
                .filter(c -> hasPeriodOverlap(c, course))
                .filter(c -> hasWeekOverlap(c, course))
                .map(this::toVO)
                .collect(Collectors.toList());
    }

    private boolean hasDayOverlap(Course c, List<Integer> days) {
        List<Integer> cDays = parseDayOfWeek(c.getDayOfWeek());
        return cDays.stream().anyMatch(days::contains);
    }

    private boolean hasPeriodOverlap(Course a, Course b) {
        return a.getPeriodStart() <= b.getPeriodEnd() && a.getPeriodEnd() >= b.getPeriodStart();
    }

    private boolean hasWeekOverlap(Course a, Course b) {
        return a.getWeekStart() <= b.getWeekEnd() && a.getWeekEnd() >= b.getWeekStart();
    }

    private boolean isCourseOnDay(Course c, int dayOfWeek) {
        List<Integer> days = parseDayOfWeek(c.getDayOfWeek());
        return days.contains(dayOfWeek);
    }

    private boolean isInWeekRange(Course c, int currentWeek) {
        return currentWeek >= c.getWeekStart() && currentWeek <= c.getWeekEnd();
    }

    private boolean matchesWeekType(Course c, int currentWeek) {
        return switch (c.getWeekType()) {
            case "ODD" -> currentWeek % 2 == 1;
            case "EVEN" -> currentWeek % 2 == 0;
            default -> true; // ALL
        };
    }
}
```

- [ ] **Step 3: 验证编译**

```bash
cd backend && mvn compile -pl youshu-course -am -q
```
Expected: BUILD SUCCESS

- [ ] **Step 4: 提交**

```bash
git add backend/youshu-course/src/main/java/com/youshu/course/service/
git commit -m "feat(course): 实现 CourseService（CRUD + 冲突检测 + 今日课程）"
```

---

### Task 5: 实现 PeriodSettingService

**Files:**
- Create: `backend/youshu-course/src/main/java/com/youshu/course/service/PeriodSettingService.java`
- Create: `backend/youshu-course/src/main/java/com/youshu/course/service/impl/PeriodSettingServiceImpl.java`

**Interfaces:**
- Consumes: `PeriodSettingMapper` (Task 2), DTOs (Task 3), `UserContext` (existing)
- Produces: `PeriodSettingService` 接口 + 实现，提供懒初始化 + 批量更新 + 重置默认

- [ ] **Step 1: 创建 PeriodSettingService 接口**

`backend/youshu-course/src/main/java/com/youshu/course/service/PeriodSettingService.java`:
```java
package com.youshu.course.service;

import com.youshu.course.model.dto.PeriodSettingDTO;

import java.util.List;

/**
 * 节次设置服务接口
 */
public interface PeriodSettingService {

    /** 获取或懒初始化当前学期的节次设置 */
    List<PeriodSettingDTO> getOrInit(String semester);

    /** 批量更新节次（替换式） */
    List<PeriodSettingDTO> updateSettings(com.youshu.course.model.dto.PeriodSettingBatchUpdateRequest request);

    /** 恢复默认 12 节模板 */
    List<PeriodSettingDTO> resetToDefault(String semester);
}
```

- [ ] **Step 2: 创建 PeriodSettingServiceImpl**

`backend/youshu-course/src/main/java/com/youshu/course/service/impl/PeriodSettingServiceImpl.java`:
```java
package com.youshu.course.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.youshu.course.entity.PeriodSetting;
import com.youshu.course.mapper.PeriodSettingMapper;
import com.youshu.course.model.dto.PeriodSettingBatchUpdateRequest;
import com.youshu.course.model.dto.PeriodSettingDTO;
import com.youshu.course.service.PeriodSettingService;
import com.youshu.security.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 节次设置服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PeriodSettingServiceImpl implements PeriodSettingService {

    private final PeriodSettingMapper periodSettingMapper;

    /** 默认 12 节模板 */
    private static final int[][] DEFAULT_PERIODS = {
        {1,  8, 0,  8,45},  {2,  8,55,  9,40},
        {3, 10, 0, 10,45},  {4, 10,55, 11,40},
        {5, 14, 0, 14,45},  {6, 14,55, 15,40},
        {7, 16, 0, 16,45},  {8, 16,55, 17,40},
        {9, 19, 0, 19,45},  {10,19,55, 20,40},
        {11,20,50, 21,35},  {12,21,45, 22,30},
    };

    @Override
    public List<PeriodSettingDTO> getOrInit(String semester) {
        Long userId = UserContext.getUserId();

        List<PeriodSetting> settings = periodSettingMapper.selectList(
                new LambdaQueryWrapper<PeriodSetting>()
                        .eq(PeriodSetting::getUserId, userId)
                        .eq(PeriodSetting::getSemester, semester)
                        .orderByAsc(PeriodSetting::getPeriodNumber)
        );

        if (settings.isEmpty()) {
            // 懒初始化默认模板
            settings = createDefaultSettings(userId, semester);
            log.info("懒初始化节次设置: userId={}, semester={}, count={}", userId, semester, settings.size());
        }

        return settings.stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public List<PeriodSettingDTO> updateSettings(PeriodSettingBatchUpdateRequest request) {
        Long userId = UserContext.getUserId();
        String semester = request.getSemester();

        // 删除旧数据
        periodSettingMapper.delete(
                new LambdaQueryWrapper<PeriodSetting>()
                        .eq(PeriodSetting::getUserId, userId)
                        .eq(PeriodSetting::getSemester, semester)
        );

        // 写入新数据
        List<PeriodSetting> settings = new ArrayList<>();
        for (PeriodSettingDTO dto : request.getPeriods()) {
            PeriodSetting setting = new PeriodSetting();
            setting.setUserId(userId);
            setting.setSemester(semester);
            setting.setPeriodNumber(dto.getPeriodNumber());
            setting.setStartTime(dto.getStartTime());
            setting.setEndTime(dto.getEndTime());
            setting.setLabel(dto.getLabel());
            settings.add(setting);
            periodSettingMapper.insert(setting);
        }

        log.info("节次设置更新成功: userId={}, semester={}, count={}", userId, semester, settings.size());
        return settings.stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public List<PeriodSettingDTO> resetToDefault(String semester) {
        Long userId = UserContext.getUserId();

        // 删除旧数据
        periodSettingMapper.delete(
                new LambdaQueryWrapper<PeriodSetting>()
                        .eq(PeriodSetting::getUserId, userId)
                        .eq(PeriodSetting::getSemester, semester)
        );

        // 创建默认模板
        List<PeriodSetting> settings = createDefaultSettings(userId, semester);
        log.info("节次设置重置为默认: userId={}, semester={}", userId, semester);
        return settings.stream().map(this::toDTO).collect(Collectors.toList());
    }

    // ========== 私有方法 ==========

    private List<PeriodSetting> createDefaultSettings(Long userId, String semester) {
        List<PeriodSetting> settings = new ArrayList<>();
        for (int[] p : DEFAULT_PERIODS) {
            PeriodSetting setting = new PeriodSetting();
            setting.setUserId(userId);
            setting.setSemester(semester);
            setting.setPeriodNumber(p[0]);
            setting.setStartTime(LocalTime.of(p[1], p[2]));
            setting.setEndTime(LocalTime.of(p[3], p[4]));
            setting.setLabel("第" + p[0] + "节");
            periodSettingMapper.insert(setting);
            settings.add(setting);
        }
        return settings;
    }

    private PeriodSettingDTO toDTO(PeriodSetting setting) {
        PeriodSettingDTO dto = new PeriodSettingDTO();
        dto.setPeriodNumber(setting.getPeriodNumber());
        dto.setStartTime(setting.getStartTime());
        dto.setEndTime(setting.getEndTime());
        dto.setLabel(setting.getLabel());
        return dto;
    }
}
```

- [ ] **Step 3: 验证编译**

```bash
cd backend && mvn compile -pl youshu-course -am -q
```
Expected: BUILD SUCCESS

- [ ] **Step 4: 提交**

```bash
git add backend/youshu-course/src/main/java/com/youshu/course/service/
git commit -m "feat(course): 实现 PeriodSettingService（懒初始化 + 批量更新 + 重置）"
```

---

### Task 6: 创建 CourseController

**Files:**
- Create: `backend/youshu-course/src/main/java/com/youshu/course/controller/CourseController.java`

**Interfaces:**
- Consumes: `CourseService` (Task 4), `Result<T>` (existing), `UserContext` (existing)
- Produces: REST API `/api/v1/courses` — 7 个端点

- [ ] **Step 1: 创建 CourseController**

`backend/youshu-course/src/main/java/com/youshu/course/controller/CourseController.java`:
```java
package com.youshu.course.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.youshu.common.Result;
import com.youshu.course.model.dto.BatchDeleteRequest;
import com.youshu.course.model.dto.CourseRequest;
import com.youshu.course.model.dto.CourseVO;
import com.youshu.course.service.CourseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 课程接口 — CRUD + 批量删除 + 今日课程
 */
@Tag(name = "课程", description = "课程 CRUD、今日课程")
@RestController
@RequestMapping("/api/v1/courses")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;

    @Operation(summary = "分页查询课程列表")
    @GetMapping
    public Result<Page<CourseVO>> list(
            @RequestParam String semester,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "50") int pageSize) {
        Page<CourseVO> result = courseService.listCourses(semester, keyword, page, pageSize);
        return Result.ok(result);
    }

    @Operation(summary = "查询课程详情")
    @GetMapping("/{id}")
    public Result<CourseVO> get(@PathVariable Long id) {
        CourseVO vo = courseService.getCourse(id);
        return Result.ok(vo);
    }

    @Operation(summary = "新增课程")
    @PostMapping
    public Result<CourseVO> create(@Valid @RequestBody CourseRequest request) {
        CourseVO vo = courseService.createCourse(request);
        return Result.ok(vo, "课程添加成功");
    }

    @Operation(summary = "更新课程")
    @PutMapping("/{id}")
    public Result<CourseVO> update(@PathVariable Long id, @Valid @RequestBody CourseRequest request) {
        CourseVO vo = courseService.updateCourse(id, request);
        return Result.ok(vo, "课程更新成功");
    }

    @Operation(summary = "删除课程")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        courseService.deleteCourse(id);
        return Result.ok(null, "课程删除成功");
    }

    @Operation(summary = "批量删除课程")
    @DeleteMapping("/batch")
    public Result<Void> batchDelete(@Valid @RequestBody BatchDeleteRequest request) {
        courseService.batchDelete(request.getIds());
        return Result.ok(null, "批量删除成功");
    }

    @Operation(summary = "今日课程")
    @GetMapping("/today")
    public Result<List<CourseVO>> today() {
        List<CourseVO> courses = courseService.getTodayCourses();
        return Result.ok(courses);
    }
}
```

- [ ] **Step 2: 验证编译**

```bash
cd backend && mvn compile -pl youshu-course -am -q
```
Expected: BUILD SUCCESS

- [ ] **Step 3: 提交**

```bash
git add backend/youshu-course/src/main/java/com/youshu/course/controller/CourseController.java
git commit -m "feat(course): 添加 CourseController（7 个 CRUD 端点）"
```

---

### Task 7: 创建 PeriodSettingController

**Files:**
- Create: `backend/youshu-course/src/main/java/com/youshu/course/controller/PeriodSettingController.java`

**Interfaces:**
- Consumes: `PeriodSettingService` (Task 5), `Result<T>` (existing)
- Produces: REST API `/api/v1/period-settings` — 3 个端点

- [ ] **Step 1: 创建 PeriodSettingController**

`backend/youshu-course/src/main/java/com/youshu/course/controller/PeriodSettingController.java`:
```java
package com.youshu.course.controller;

import com.youshu.common.Result;
import com.youshu.course.model.dto.PeriodSettingBatchUpdateRequest;
import com.youshu.course.model.dto.PeriodSettingDTO;
import com.youshu.course.service.PeriodSettingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 节次设置接口 — 懒初始化、批量更新、重置默认
 */
@Tag(name = "节次设置", description = "节次管理（每学期独立）")
@RestController
@RequestMapping("/api/v1/period-settings")
@RequiredArgsConstructor
public class PeriodSettingController {

    private final PeriodSettingService periodSettingService;

    @Operation(summary = "获取节次设置（不存在则自动初始化默认模板）")
    @GetMapping
    public Result<List<PeriodSettingDTO>> get(@RequestParam String semester) {
        List<PeriodSettingDTO> settings = periodSettingService.getOrInit(semester);
        return Result.ok(settings);
    }

    @Operation(summary = "批量更新节次设置")
    @PutMapping
    public Result<List<PeriodSettingDTO>> update(@Valid @RequestBody PeriodSettingBatchUpdateRequest request) {
        List<PeriodSettingDTO> settings = periodSettingService.updateSettings(request);
        return Result.ok(settings, "节次设置更新成功");
    }

    @Operation(summary = "恢复默认节次模板")
    @PostMapping("/reset")
    public Result<List<PeriodSettingDTO>> reset(@RequestParam String semester) {
        List<PeriodSettingDTO> settings = periodSettingService.resetToDefault(semester);
        return Result.ok(settings, "已恢复默认模板");
    }
}
```

- [ ] **Step 2: 验证编译**

```bash
cd backend && mvn compile -pl youshu-course -am -q
```
Expected: BUILD SUCCESS

- [ ] **Step 3: 提交**

```bash
git add backend/youshu-course/src/main/java/com/youshu/course/controller/PeriodSettingController.java
git commit -m "feat(course): 添加 PeriodSettingController（懒初始化 + 批量更新 + 重置）"
```

---

### Task 8: 编写课程集成测试

**Files:**
- Create: `backend/youshu-web/src/test/java/com/youshu/CourseControllerTest.java`
- Modify: `backend/youshu-web/src/test/java/com/youshu/BaseIntegrationTest.java` — 增加 course 和 period_setting 表清理

**Interfaces:**
- Consumes: `BaseIntegrationTest` (existing), H2 schema (existing)
- Produces: 8 个集成测试用例覆盖 Course API

- [ ] **Step 1: 更新 BaseIntegrationTest，增加 course 表清理逻辑**

在 `setUp()` 方法的清理部分添加两行：

`backend/youshu-web/src/test/java/com/youshu/BaseIntegrationTest.java` — 在 `jdbcTemplate.execute("DELETE FROM invite_link");` 之前插入：

```java
jdbcTemplate.execute("DELETE FROM period_setting");
jdbcTemplate.execute("DELETE FROM course");
```

同时在 H2 自增重置部分添加：

```java
jdbcTemplate.execute("ALTER TABLE course ALTER COLUMN id RESTART WITH 1");
jdbcTemplate.execute("ALTER TABLE period_setting ALTER COLUMN id RESTART WITH 1");
```

- [ ] **Step 2: 创建 CourseControllerTest**

`backend/youshu-web/src/test/java/com/youshu/CourseControllerTest.java`:
```java
package com.youshu;

import com.youshu.course.model.dto.BatchDeleteRequest;
import com.youshu.course.model.dto.CourseRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 课程接口集成测试
 */
@DisplayName("CourseController 集成测试")
class CourseControllerTest extends BaseIntegrationTest {

    // ===== 辅助方法 =====
    private String createTestCourse(String name) throws Exception {
        CourseRequest request = new CourseRequest();
        request.setName(name);
        request.setDayOfWeek(List.of(1, 3, 5));
        request.setPeriodStart(1);
        request.setPeriodEnd(2);
        request.setWeekStart(1);
        request.setWeekEnd(16);
        request.setWeekType("ALL");
        request.setSemester("2026-2027-1");
        request.setLocation("教学楼101");

        String response = mockMvc.perform(post("/api/v1/courses")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("data").get("id").asText();
    }

    @Nested
    @DisplayName("POST /api/v1/courses — 新增课程")
    class CreateCourse {

        @Test
        @DisplayName("正常新增 → 返回课程 VO")
        void shouldCreateCourse() throws Exception {
            CourseRequest request = new CourseRequest();
            request.setName("高等数学");
            request.setDayOfWeek(List.of(1, 3, 5));
            request.setPeriodStart(1);
            request.setPeriodEnd(2);
            request.setWeekStart(1);
            request.setWeekEnd(16);
            request.setWeekType("ALL");
            request.setSemester("2026-2027-1");
            request.setTeacher("张教授");
            request.setLocation("教学楼101");
            request.setColor("#4A90D9");

            mockMvc.perform(post("/api/v1/courses")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.name").value("高等数学"))
                    .andExpect(jsonPath("$.data.teacher").value("张教授"))
                    .andExpect(jsonPath("$.data.dayOfWeek[0]").value(1))
                    .andExpect(jsonPath("$.data.dayOfWeek[1]").value(3))
                    .andExpect(jsonPath("$.data.color").value("#4A90D9"));
        }

        @Test
        @DisplayName("课程名称为空 → 校验失败")
        void shouldFailWithEmptyName() throws Exception {
            CourseRequest request = new CourseRequest();
            request.setName("");
            request.setDayOfWeek(List.of(1));
            request.setPeriodStart(1);
            request.setPeriodEnd(2);
            request.setWeekStart(1);
            request.setWeekEnd(16);
            request.setWeekType("ALL");
            request.setSemester("2026-2027-1");

            mockMvc.perform(post("/api/v1/courses")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("未登录 → 401")
        void shouldFailWithoutAuth() throws Exception {
            CourseRequest request = new CourseRequest();
            request.setName("test");
            request.setDayOfWeek(List.of(1));
            request.setPeriodStart(1);
            request.setPeriodEnd(2);
            request.setWeekStart(1);
            request.setWeekEnd(16);
            request.setWeekType("ALL");
            request.setSemester("2026-2027-1");

            mockMvc.perform(post("/api/v1/courses")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().is(401));
        }
    }

    @Nested
    @DisplayName("GET /api/v1/courses — 查询课程列表")
    class ListCourses {

        @Test
        @DisplayName("按学期查询 → 只返回该学期课程")
        void shouldListBySemester() throws Exception {
            createTestCourse("高数");
            createTestCourse("线代");

            mockMvc.perform(get("/api/v1/courses")
                            .header("Authorization", "Bearer " + userToken)
                            .param("semester", "2026-2027-1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.records.length()").value(2))
                    .andExpect(jsonPath("$.data.total").value(2));
        }

        @Test
        @DisplayName("用户隔离 → 只返回自己的课程")
        void shouldIsolateByUser() throws Exception {
            createTestCourse("user_course");

            mockMvc.perform(get("/api/v1/courses")
                            .header("Authorization", "Bearer " + adminToken)
                            .param("semester", "2026-2027-1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.records.length()").value(0));
        }
    }

    @Nested
    @DisplayName("GET /api/v1/courses/{id} — 课程详情")
    class GetCourse {

        @Test
        @DisplayName("正常查询 → 返回课程详情")
        void shouldGetCourse() throws Exception {
            String id = createTestCourse("测试课程");

            mockMvc.perform(get("/api/v1/courses/" + id)
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.name").value("测试课程"));
        }

        @Test
        @DisplayName("跨用户查询 → 404")
        void shouldFailCrossUser() throws Exception {
            String id = createTestCourse("user_course");

            mockMvc.perform(get("/api/v1/courses/" + id)
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(404));
        }
    }

    @Nested
    @DisplayName("PUT /api/v1/courses/{id} — 更新课程")
    class UpdateCourse {

        @Test
        @DisplayName("正常更新 → 返回更新后 VO")
        void shouldUpdateCourse() throws Exception {
            String id = createTestCourse("原课程名");

            CourseRequest request = new CourseRequest();
            request.setName("新课程名");
            request.setDayOfWeek(List.of(2, 4));
            request.setPeriodStart(3);
            request.setPeriodEnd(4);
            request.setWeekStart(2);
            request.setWeekEnd(18);
            request.setWeekType("ODD");
            request.setSemester("2026-2027-1");

            mockMvc.perform(put("/api/v1/courses/" + id)
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.name").value("新课程名"))
                    .andExpect(jsonPath("$.data.weekType").value("ODD"));
        }

        @Test
        @DisplayName("跨用户更新 → 404")
        void shouldFailCrossUser() throws Exception {
            String id = createTestCourse("user_course");

            CourseRequest request = new CourseRequest();
            request.setName("hacked");
            request.setDayOfWeek(List.of(1));
            request.setPeriodStart(1);
            request.setPeriodEnd(2);
            request.setWeekStart(1);
            request.setWeekEnd(16);
            request.setWeekType("ALL");
            request.setSemester("2026-2027-1");

            mockMvc.perform(put("/api/v1/courses/" + id)
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(404));
        }
    }

    @Nested
    @DisplayName("DELETE /api/v1/courses/{id} — 删除课程")
    class DeleteCourse {

        @Test
        @DisplayName("正常删除 → 成功")
        void shouldDeleteCourse() throws Exception {
            String id = createTestCourse("待删课程");

            mockMvc.perform(delete("/api/v1/courses/" + id)
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            // 验证已删除
            mockMvc.perform(get("/api/v1/courses/" + id)
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(jsonPath("$.code").value(404));
        }

        @Test
        @DisplayName("跨用户删除 → 404")
        void shouldFailCrossUser() throws Exception {
            String id = createTestCourse("user_course");

            mockMvc.perform(delete("/api/v1/courses/" + id)
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(404));
        }
    }

    @Nested
    @DisplayName("DELETE /api/v1/courses/batch — 批量删除")
    class BatchDelete {

        @Test
        @DisplayName("正常批量删除 → 成功")
        void shouldBatchDelete() throws Exception {
            String id1 = createTestCourse("课程A");
            String id2 = createTestCourse("课程B");

            BatchDeleteRequest req = new BatchDeleteRequest();
            req.setIds(List.of(Long.parseLong(id1), Long.parseLong(id2)));

            mockMvc.perform(delete("/api/v1/courses/batch")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));
        }
    }

    @Nested
    @DisplayName("GET /api/v1/courses/today — 今日课程")
    class TodayCourses {

        @Test
        @DisplayName("查询今日课程 → 返回列表")
        void shouldGetTodayCourses() throws Exception {
            mockMvc.perform(get("/api/v1/courses/today")
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data").isArray());
        }
    }
}
```

- [ ] **Step 3: 运行测试验证全部通过**

```bash
cd backend && mvn test -pl youshu-web -am -q
```
Expected: Tests run: X, Failures: 0, Errors: 0

- [ ] **Step 4: 提交**

```bash
git add backend/youshu-web/src/test/java/com/youshu/BaseIntegrationTest.java backend/youshu-web/src/test/java/com/youshu/CourseControllerTest.java
git commit -m "test(course): 添加 CourseController 集成测试（8 个用例）"
```

---

### Task 9: 编写节次设置集成测试

**Files:**
- Create: `backend/youshu-web/src/test/java/com/youshu/PeriodSettingControllerTest.java`

**Interfaces:**
- Consumes: `BaseIntegrationTest` (updated in Task 8)
- Produces: 4 个集成测试用例

- [ ] **Step 1: 创建 PeriodSettingControllerTest**

`backend/youshu-web/src/test/java/com/youshu/PeriodSettingControllerTest.java`:
```java
package com.youshu;

import com.youshu.course.model.dto.PeriodSettingBatchUpdateRequest;
import com.youshu.course.model.dto.PeriodSettingDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.LocalTime;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 节次设置接口集成测试
 */
@DisplayName("PeriodSettingController 集成测试")
class PeriodSettingControllerTest extends BaseIntegrationTest {

    @Nested
    @DisplayName("GET /api/v1/period-settings — 获取节次（懒初始化）")
    class GetPeriodSettings {

        @Test
        @DisplayName("首次请求 → 自动创建 12 节默认模板")
        void shouldAutoInit() throws Exception {
            mockMvc.perform(get("/api/v1/period-settings")
                            .header("Authorization", "Bearer " + userToken)
                            .param("semester", "2026-2027-1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.length()").value(12))
                    .andExpect(jsonPath("$.data[0].periodNumber").value(1))
                    .andExpect(jsonPath("$.data[0].label").value("第1节"));
        }

        @Test
        @DisplayName("再次请求 → 不重复创建")
        void shouldNotDuplicate() throws Exception {
            // 第一次
            mockMvc.perform(get("/api/v1/period-settings")
                            .header("Authorization", "Bearer " + userToken)
                            .param("semester", "2026-2027-1"))
                    .andExpect(jsonPath("$.data.length()").value(12));

            // 第二次
            mockMvc.perform(get("/api/v1/period-settings")
                            .header("Authorization", "Bearer " + userToken)
                            .param("semester", "2026-2027-1"))
                    .andExpect(jsonPath("$.data.length()").value(12));
        }

        @Test
        @DisplayName("不同学期 → 各自独立")
        void shouldIsolateBySemester() throws Exception {
            mockMvc.perform(get("/api/v1/period-settings")
                            .header("Authorization", "Bearer " + userToken)
                            .param("semester", "2026-2027-1"))
                    .andExpect(jsonPath("$.data.length()").value(12));

            mockMvc.perform(get("/api/v1/period-settings")
                            .header("Authorization", "Bearer " + userToken)
                            .param("semester", "2026-2027-2"))
                    .andExpect(jsonPath("$.data.length()").value(12));
        }
    }

    @Nested
    @DisplayName("POST /api/v1/period-settings/reset — 恢复默认")
    class ResetPeriodSettings {

        @Test
        @DisplayName("重置为默认 → 返回 12 节")
        void shouldResetToDefault() throws Exception {
            mockMvc.perform(post("/api/v1/period-settings/reset")
                            .header("Authorization", "Bearer " + userToken)
                            .param("semester", "2026-2027-1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.length()").value(12));
        }
    }
}
```

- [ ] **Step 2: 运行测试验证全部通过**

```bash
cd backend && mvn test -pl youshu-web -am -Dtest="PeriodSettingControllerTest,CourseControllerTest" -q
```
Expected: Tests run: X, Failures: 0, Errors: 0

- [ ] **Step 3: 提交**

```bash
git add backend/youshu-web/src/test/java/com/youshu/PeriodSettingControllerTest.java
git commit -m "test(course): 添加 PeriodSettingController 集成测试（4 个用例）"
```

---

### Task 10: 扩展前端 API 层

**Files:**
- Modify: `frontend/src/api/course.js`
- Create: `frontend/src/api/period-setting.js`

**Interfaces:**
- Consumes: `http` instance (existing `frontend/src/api/index.js`)
- Produces: 封装所有课程和节次 API 调用

- [ ] **Step 1: 更新 course.js，补充完整 API**

`frontend/src/api/course.js` — 替换当前内容为：
```js
import http from './index'

/**
 * 课程 API
 */
export function getCourses(params) {
  return http.get('/courses', { params })
}

export function getCourse(id) {
  return http.get(`/courses/${id}`)
}

export function createCourse(data) {
  return http.post('/courses', data)
}

export function updateCourse(id, data) {
  return http.put(`/courses/${id}`, data)
}

export function deleteCourse(id) {
  return http.delete(`/courses/${id}`)
}

export function batchDeleteCourses(ids) {
  return http.delete('/courses/batch', { data: { ids } })
}

export function getTodayCourses() {
  return http.get('/courses/today')
}
```

- [ ] **Step 2: 创建 period-setting.js**

`frontend/src/api/period-setting.js`:
```js
import http from './index'

/**
 * 节次设置 API
 */
export function getPeriodSettings(semester) {
  return http.get('/period-settings', { params: { semester } })
}

export function updatePeriodSettings(data) {
  return http.put('/period-settings', data)
}

export function resetPeriodSettings(semester) {
  return http.post('/period-settings/reset', null, { params: { semester } })
}
```

- [ ] **Step 3: 提交**

```bash
git add frontend/src/api/course.js frontend/src/api/period-setting.js
git commit -m "feat(course): 扩展前端 API 层（课程 7 个 + 节次 3 个接口）"
```

---

### Task 11: 创建 useCourseStore (Pinia)

**Files:**
- Create: `frontend/src/stores/course.js`

**Interfaces:**
- Consumes: API 函数 (Task 10)
- Produces: `useCourseStore` — 管理当前学期、当前周、课程列表、节次设置、视图模式

- [ ] **Step 1: 创建 useCourseStore**

`frontend/src/stores/course.js`:
```js
import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { getCourses, createCourse, updateCourse, deleteCourse, batchDeleteCourses, getTodayCourses } from '@/api/course'
import { getPeriodSettings, updatePeriodSettings, resetPeriodSettings } from '@/api/period-setting'

export const useCourseStore = defineStore('course', () => {
  // ===== 状态 =====
  const courses = ref([])
  const periodSettings = ref([])
  const currentSemester = ref(computeCurrentSemester())
  const currentWeek = ref(1)
  const activeView = ref('grid') // 'grid' | 'list'
  const loading = ref(false)

  // ===== 计算属性 =====
  const maxWeek = computed(() => Math.max(...courses.value.map(c => c.weekEnd), 16))

  // ===== 学期自动计算 =====
  function computeCurrentSemester() {
    const now = new Date()
    const year = now.getFullYear()
    const month = now.getMonth() + 1 // 0-based
    if (month >= 8) {
      return `${year}-${year + 1}-1`
    } else {
      return `${year - 1}-${year}-2`
    }
  }

  // ===== 课程操作 =====
  async function fetchCourses(keyword = '') {
    loading.value = true
    try {
      const params = { semester: currentSemester.value, pageSize: 100 }
      if (keyword) params.keyword = keyword
      const res = await getCourses(params)
      courses.value = res.data.records || []
      return res
    } finally {
      loading.value = false
    }
  }

  async function addCourse(data) {
    const res = await createCourse(data)
    if (res.data?.conflicts?.length > 0) {
      return { conflicts: res.data.conflicts }
    }
    await fetchCourses()
    return { success: true }
  }

  async function editCourse(id, data) {
    const res = await updateCourse(id, data)
    if (res.data?.conflicts?.length > 0) {
      return { conflicts: res.data.conflicts }
    }
    await fetchCourses()
    return { success: true }
  }

  async function removeCourse(id) {
    await deleteCourse(id)
    await fetchCourses()
  }

  async function batchRemoveCourses(ids) {
    await batchDeleteCourses(ids)
    await fetchCourses()
  }

  // ===== 节次操作 =====
  async function fetchPeriodSettings() {
    const res = await getPeriodSettings(currentSemester.value)
    periodSettings.value = res.data || []
    return res
  }

  async function savePeriodSettings(data) {
    const res = await updatePeriodSettings({
      semester: currentSemester.value,
      periods: data,
    })
    periodSettings.value = res.data || []
    return res
  }

  async function resetToDefault() {
    const res = await resetPeriodSettings(currentSemester.value)
    periodSettings.value = res.data || []
    return res
  }

  // ===== 视图切换 =====
  function setView(view) {
    activeView.value = view
  }

  function setSemester(semester) {
    currentSemester.value = semester
    fetchCourses()
    fetchPeriodSettings()
  }

  function setWeek(week) {
    currentWeek.value = week
  }

  return {
    courses, periodSettings, currentSemester, currentWeek, activeView, loading, maxWeek,
    fetchCourses, addCourse, editCourse, removeCourse, batchRemoveCourses,
    fetchPeriodSettings, savePeriodSettings, resetToDefault,
    setView, setSemester, setWeek,
  }
})
```

- [ ] **Step 2: 提交**

```bash
git add frontend/src/stores/course.js
git commit -m "feat(course): 创建 useCourseStore（课程 + 节次状态管理）"
```

---

### Task 12: 创建 CourseEditDialog 组件

**Files:**
- Create: `frontend/src/components/course/CourseEditDialog.vue`

**Interfaces:**
- Props: `visible` (Boolean), `course` (Object | null) — null 表示新增模式
- Emits: `update:visible`, `saved`
- Consumes: `useCourseStore` (Task 11)

- [ ] **Step 1: 创建 CourseEditDialog**

`frontend/src/components/course/CourseEditDialog.vue`:
```vue
<script setup>
import { ref, watch, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useCourseStore } from '@/stores/course'

const props = defineProps({
  visible: { type: Boolean, default: false },
  course: { type: Object, default: null },
})
const emit = defineEmits(['update:visible', 'saved'])

const store = useCourseStore()
const formRef = ref(null)
const loading = ref(false)
const conflicts = ref([])

const isEdit = computed(() => !!props.course)

const colors = [
  '#4A90D9', '#5CB85C', '#F0AD4E', '#9B59B6', '#E91E63',
  '#5BC0DE', '#7F8C8D', '#E74C3C', '#8D6E63', '#3F51B5',
]

const form = ref({
  name: '', teacher: '', location: '', dayOfWeek: [], periodStart: 1, periodEnd: 2,
  weekStart: 1, weekEnd: 16, weekType: 'ALL', color: '#4A90D9',
  courseType: '', semester: store.currentSemester, remark: '',
})

const rules = {
  name: [{ required: true, message: '请输入课程名称', trigger: 'blur' }],
  dayOfWeek: [{ required: true, message: '请选择上课周几', trigger: 'change' }],
  periodStart: [{ required: true, message: '请选择起始节次', trigger: 'change' }],
  periodEnd: [{ required: true, message: '请选择结束节次', trigger: 'change' }],
  weekStart: [{ required: true, message: '请填写起始周', trigger: 'blur' }],
  weekEnd: [{ required: true, message: '请填写结束周', trigger: 'blur' }],
  weekType: [{ required: true, message: '请选择单双周', trigger: 'change' }],
}

const weekDayOptions = [
  { label: '周一', value: 1 }, { label: '周二', value: 2 }, { label: '周三', value: 3 },
  { label: '周四', value: 4 }, { label: '周五', value: 5 }, { label: '周六', value: 6 }, { label: '周日', value: 7 },
]

watch(() => props.visible, (val) => {
  if (val) {
    conflicts.value = []
    if (props.course) {
      form.value = {
        name: props.course.name || '',
        teacher: props.course.teacher || '',
        location: props.course.location || '',
        dayOfWeek: [...(props.course.dayOfWeek || [])],
        periodStart: props.course.periodStart || 1,
        periodEnd: props.course.periodEnd || 2,
        weekStart: props.course.weekStart || 1,
        weekEnd: props.course.weekEnd || 16,
        weekType: props.course.weekType || 'ALL',
        color: props.course.color || '#4A90D9',
        courseType: props.course.courseType || '',
        semester: props.course.semester || store.currentSemester,
        remark: props.course.remark || '',
      }
    } else {
      form.value = {
        name: '', teacher: '', location: '', dayOfWeek: [], periodStart: 1, periodEnd: 2,
        weekStart: 1, weekEnd: 16, weekType: 'ALL', color: '#4A90D9',
        courseType: '', semester: store.currentSemester, remark: '',
      }
    }
  }
})

async function handleSubmit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    const data = { ...form.value }
    if (isEdit.value) {
      const result = await store.editCourse(props.course.id, data)
      if (result.conflicts?.length) {
        conflicts.value = result.conflicts
        ElMessageBox.confirm(
          `该时段已有 ${result.conflicts.map(c => c.name).join('、')}，确认保存？`,
          '时间冲突警告',
          { confirmButtonText: '仍然保存', cancelButtonText: '取消', type: 'warning' }
        ).then(async () => {
          await store.addCourse(data)
          emit('saved')
          emit('update:visible', false)
        }).catch(() => {})
        return
      }
    } else {
      const result = await store.addCourse(data)
      if (result.conflicts?.length) {
        conflicts.value = result.conflicts
        ElMessageBox.confirm(
          `该时段已有 ${result.conflicts.map(c => c.name).join('、')}，确认保存？`,
          '时间冲突警告',
          { confirmButtonText: '仍然保存', cancelButtonText: '取消', type: 'warning' }
        ).then(async () => {
          await store.addCourse(data)
          emit('saved')
          emit('update:visible', false)
        }).catch(() => {})
        return
      }
    }
    emit('saved')
    emit('update:visible', false)
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('保存失败')
  } finally {
    loading.value = false
  }
}

async function handleDelete() {
  try {
    await ElMessageBox.confirm('确定删除该课程？', '确认删除', { type: 'warning' })
    await store.removeCourse(props.course.id)
    ElMessage.success('删除成功')
    emit('saved')
    emit('update:visible', false)
  } catch (e) {
    // 取消不处理
  }
}
</script>

<template>
  <el-dialog
    :model-value="visible"
    @update:model-value="$emit('update:visible', $event)"
    :title="isEdit ? '编辑课程' : '添加课程'"
    width="580px"
    destroy-on-close
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
      <el-form-item label="课程名称" prop="name">
        <el-input v-model="form.name" placeholder="如：高等数学" maxlength="100" />
      </el-form-item>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="教师">
            <el-input v-model="form.teacher" placeholder="选填" maxlength="50" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="地点">
            <el-input v-model="form.location" placeholder="选填" maxlength="100" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-form-item label="上课周几" prop="dayOfWeek">
        <el-checkbox-group v-model="form.dayOfWeek">
          <el-checkbox v-for="d in weekDayOptions" :key="d.value" :label="d.value">{{ d.label }}</el-checkbox>
        </el-checkbox-group>
      </el-form-item>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="起始节次" prop="periodStart">
            <el-input-number v-model="form.periodStart" :min="1" :max="12" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="结束节次" prop="periodEnd">
            <el-input-number v-model="form.periodEnd" :min="1" :max="12" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="起始周" prop="weekStart">
            <el-input-number v-model="form.weekStart" :min="1" :max="20" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="结束周" prop="weekEnd">
            <el-input-number v-model="form.weekEnd" :min="1" :max="20" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-form-item label="单双周" prop="weekType">
        <el-radio-group v-model="form.weekType">
          <el-radio label="ALL">每周</el-radio>
          <el-radio label="ODD">单周</el-radio>
          <el-radio label="EVEN">双周</el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="颜色标签">
        <div class="color-picker">
          <span
            v-for="c in colors" :key="c"
            class="color-dot"
            :class="{ active: form.color === c }"
            :style="{ backgroundColor: c }"
            @click="form.color = c"
          />
        </div>
      </el-form-item>
      <el-form-item label="课程类型">
        <el-select v-model="form.courseType" placeholder="选填" clearable style="width: 100%">
          <el-option label="必修" value="REQUIRED" />
          <el-option label="选修" value="ELECTIVE" />
          <el-option label="公选" value="PUBLIC" />
        </el-select>
      </el-form-item>
      <el-form-item label="学期">
        <el-input :model-value="form.semester" disabled />
      </el-form-item>
      <el-form-item label="备注">
        <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="200" show-word-limit placeholder="选填" />
      </el-form-item>

      <!-- 冲突提示 -->
      <el-alert
        v-if="conflicts.length > 0"
        title="时间冲突"
        type="warning"
        :description="`该时段已有：${conflicts.map(c => c.name).join('、')}`"
        show-icon
        :closable="false"
        style="margin-bottom: 12px"
      />
    </el-form>

    <template #footer>
      <el-button @click="$emit('update:visible', false)">取消</el-button>
      <el-button v-if="isEdit" type="danger" @click="handleDelete">删除</el-button>
      <el-button type="primary" :loading="loading" @click="handleSubmit">
        {{ isEdit ? '保存' : '添加' }}
      </el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.color-picker {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}
.color-dot {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  cursor: pointer;
  border: 2px solid transparent;
  transition: all 0.2s;
}
.color-dot:hover {
  transform: scale(1.15);
}
.color-dot.active {
  border-color: #fff;
  box-shadow: 0 0 0 2px var(--el-color-primary), 0 2px 8px rgba(0,0,0,0.15);
}
</style>
```

- [ ] **Step 2: 提交**

```bash
git add frontend/src/components/course/CourseEditDialog.vue
git commit -m "feat(course): 创建 CourseEditDialog（新增/编辑弹窗 + 冲突提示）"
```

---

### Task 13: 创建课程网格视图组件

**Files:**
- Create: `frontend/src/components/course/CourseCell.vue`
- Create: `frontend/src/components/course/CourseGridView.vue`

**Interfaces:**
- Consumes: `useCourseStore` (Task 11)
- Produces: 7 天网格视图，课程卡片按节次合并，支持点击编辑

- [ ] **Step 1: 创建 CourseCell 子组件**

`frontend/src/components/course/CourseCell.vue`:
```vue
<script setup>
import { computed } from 'vue'
import { useCourseStore } from '@/stores/course'

const props = defineProps({
  course: { type: Object, required: true },
  currentWeek: { type: Number, required: true },
})
const emit = defineEmits(['click'])

const store = useCourseStore()

const isOutOfRange = computed(() => {
  return props.currentWeek < props.course.weekStart || props.currentWeek > props.course.weekEnd
})

const isHidden = computed(() => {
  const wt = props.course.weekType
  const week = props.currentWeek
  if (wt === 'ODD' && week % 2 === 0) return true
  if (wt === 'EVEN' && week % 2 === 1) return true
  return false
})

const weekTypeLabel = computed(() => {
  return { ODD: '单周', EVEN: '双周', ALL: '' }[props.course.weekType] || ''
})
</script>

<template>
  <div
    v-if="!isHidden"
    class="course-cell"
    :class="{ 'out-of-range': isOutOfRange }"
    :style="{ borderLeftColor: course.color }"
    @click="$emit('click', course)"
  >
    <div class="course-name">{{ course.name }}</div>
    <div v-if="course.teacher || course.location" class="course-info">
      {{ [course.location, course.teacher].filter(Boolean).join(' / ') }}
    </div>
    <div class="course-weeks">
      第 {{ course.weekStart }}-{{ course.weekEnd }} 周
      <span v-if="weekTypeLabel" class="week-type-tag">{{ weekTypeLabel }}</span>
    </div>
  </div>
</template>

<style scoped>
.course-cell {
  background: var(--el-bg-color);
  border-left: 4px solid #4A90D9;
  border-radius: 6px;
  padding: 6px 10px;
  margin: 2px 0;
  cursor: pointer;
  transition: all 0.2s;
  font-size: 13px;
  min-height: 56px;
  display: flex;
  flex-direction: column;
  justify-content: center;
}
.course-cell:hover {
  box-shadow: 0 2px 8px rgba(0,0,0,0.1);
  transform: translateY(-1px);
}
.course-cell.out-of-range {
  opacity: 0.35;
}
.course-name {
  font-weight: 600;
  color: var(--el-text-color-primary);
}
.course-info {
  font-size: 11px;
  color: var(--el-text-color-secondary);
  margin-top: 2px;
}
.course-weeks {
  font-size: 10px;
  color: var(--el-text-color-placeholder);
  margin-top: 2px;
}
.week-type-tag {
  background: var(--el-color-info-light-9);
  padding: 0 4px;
  border-radius: 3px;
  margin-left: 4px;
}
</style>
```

- [ ] **Step 2: 创建 CourseGridView 主组件**

`frontend/src/components/course/CourseGridView.vue`:
```vue
<script setup>
import { computed } from 'vue'
import { useCourseStore } from '@/stores/course'
import CourseCell from './CourseCell.vue'

const emit = defineEmits(['edit-course'])
const store = useCourseStore()

const dayHeaders = ['周一', '周二', '周三', '周四', '周五', '周六', '周日']

/** 获取某天某节次的课程列表 */
function getCoursesAt(day, period) {
  return store.courses.filter(c => {
    if (!c.dayOfWeek?.includes(day)) return false
    return period >= c.periodStart && period <= c.periodEnd
  })
}

/** 判断某门课是否在指定的 day+period 是它的起始位置 */
function isCourseStart(course, day, period) {
  return course.dayOfWeek?.includes(day) && period === course.periodStart
}

/** 计算某门课跨越的节次数量 */
function courseRowSpan(course) {
  return course.periodEnd - course.periodStart + 1
}

/** 计算某天某节次位置的所有课程（去重，且只在起始位置渲染） */
function getStartingCourses(day, period) {
  const courses = getCoursesAt(day, period)
  return courses.filter(c => isCourseStart(c, day, period))
}

const hasNoCourses = computed(() => store.courses.length === 0)

// 冲突课程合并：同一时隙多门课的宽度分配
function colSpanFor(day, period) {
  const courses = getCoursesAt(day, period)
  return courses.length > 1 ? '50%' : '100%'
}
</script>

<template>
  <div class="grid-view">
    <!-- 空状态 -->
    <el-empty v-if="hasNoCourses && !store.loading" description="还没有课程，点击「添加课程」开始吧" />

    <!-- 网格 -->
    <div v-else class="grid-table">
      <!-- 表头 -->
      <div class="grid-header">
        <div class="time-col-header">时间</div>
        <div v-for="day in dayHeaders" :key="day" class="day-col-header">{{ day }}</div>
      </div>

      <!-- 节次行 -->
      <div v-for="ps in store.periodSettings" :key="ps.periodNumber" class="grid-row">
        <div class="time-cell">
          <div class="period-num">{{ ps.periodNumber }}</div>
          <div class="period-time">{{ ps.startTime?.slice(0, 5) }}-{{ ps.endTime?.slice(0, 5) }}</div>
        </div>

        <div v-for="dayIdx in 7" :key="dayIdx" class="day-cell">
          <div
            v-for="course in getStartingCourses(dayIdx, ps.periodNumber)"
            :key="course.id"
            :style="{ height: `${courseRowSpan(course) * 100}%` }"
            class="cell-wrapper"
          >
            <CourseCell :course="course" :current-week="store.currentWeek" @click="emit('edit-course', $event)" />
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.grid-view { overflow-x: auto; }
.grid-table { min-width: 900px; }

.grid-header {
  display: grid;
  grid-template-columns: 80px repeat(7, 1fr);
  border-bottom: 2px solid var(--el-border-color);
}
.time-col-header, .day-col-header {
  padding: 10px 4px;
  text-align: center;
  font-weight: 600;
  font-size: 14px;
  color: var(--el-text-color-secondary);
}

.grid-row {
  display: grid;
  grid-template-columns: 80px repeat(7, 1fr);
  border-bottom: 1px solid var(--el-border-color-light);
  min-height: 64px;
}

.time-cell {
  padding: 4px;
  text-align: center;
  border-right: 1px solid var(--el-border-color-light);
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
}
.period-num { font-weight: 600; font-size: 13px; }
.period-time { font-size: 10px; color: var(--el-text-color-placeholder); }

.day-cell {
  padding: 2px;
  position: relative;
  border-right: 1px solid var(--el-border-color-lighter);
}

.cell-wrapper {
  width: 100%;
}
</style>
```

- [ ] **Step 3: 提交**

```bash
git add frontend/src/components/course/CourseCell.vue frontend/src/components/course/CourseGridView.vue
git commit -m "feat(course): 创建课程网格视图（7天网格 + 节次合并 + 色彩卡片）"
```

---

### Task 14: 创建课程列表视图 + 周选择器

**Files:**
- Create: `frontend/src/components/course/CourseListView.vue`
- Create: `frontend/src/components/course/WeekSelector.vue`

- [ ] **Step 1: 创建 WeekSelector**

`frontend/src/components/course/WeekSelector.vue`:
```vue
<script setup>
import { useCourseStore } from '@/stores/course'

const store = useCourseStore()
</script>

<template>
  <div class="week-selector">
    <el-button :icon="'ArrowLeft'" circle size="small" :disabled="store.currentWeek <= 1" @click="store.setWeek(store.currentWeek - 1)" />
    <span class="week-label">第 {{ store.currentWeek }} 周</span>
    <el-button :icon="'ArrowRight'" circle size="small" :disabled="store.currentWeek >= store.maxWeek" @click="store.setWeek(store.currentWeek + 1)" />
    <el-tooltip content="单周 / 双周过滤规则">
      <span class="week-type-hint">
        <el-tag size="small" type="info">单周 ●</el-tag>
        <el-tag size="small">双周 ○</el-tag>
      </span>
    </el-tooltip>
  </div>
</template>

<style scoped>
.week-selector {
  display: flex;
  align-items: center;
  gap: 8px;
}
.week-label {
  font-weight: 600;
  font-size: 15px;
  min-width: 70px;
  text-align: center;
}
.week-type-hint {
  display: flex;
  gap: 4px;
  margin-left: 4px;
}
</style>
```

- [ ] **Step 2: 创建 CourseListView**

`frontend/src/components/course/CourseListView.vue`:
```vue
<script setup>
import { ref, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useCourseStore } from '@/stores/course'

const emit = defineEmits(['edit-course'])
const store = useCourseStore()

const selectedIds = ref([])
const keyword = ref('')

const filteredCourses = computed(() => {
  if (!keyword.value) return store.courses
  const kw = keyword.value.toLowerCase()
  return store.courses.filter(c =>
    c.name.toLowerCase().includes(kw) || (c.teacher && c.teacher.toLowerCase().includes(kw))
  )
})

const weekDayLabel = (days) => {
  const map = { 1: '一', 2: '二', 3: '三', 4: '四', 5: '五', 6: '六', 7: '日' }
  return (days || []).map(d => '周' + map[d]).join('、')
}

const weekTypeLabel = { ALL: '每周', ODD: '单周', EVEN: '双周' }
const courseTypeLabel = { REQUIRED: '必修', ELECTIVE: '选修', PUBLIC: '公选' }

function handleSearch() {
  // keyword 是响应式的，computed 自动过滤
}

async function handleBatchDelete() {
  if (selectedIds.value.length === 0) {
    ElMessage.warning('请先选择课程')
    return
  }
  try {
    await ElMessageBox.confirm(`确定删除选中的 ${selectedIds.value.length} 门课程？`, '批量删除', { type: 'warning' })
    await store.batchRemoveCourses(selectedIds.value)
    ElMessage.success('批量删除成功')
    selectedIds.value = []
  } catch { /* 取消 */ }
}

function handleEdit(course) {
  emit('edit-course', course)
}
</script>

<template>
  <div class="list-view">
    <div class="list-toolbar">
      <el-input v-model="keyword" placeholder="搜索课程名或教师" clearable style="width: 260px" @input="handleSearch" />
      <el-button type="danger" plain :disabled="selectedIds.length === 0" @click="handleBatchDelete">
        批量删除 ({{ selectedIds.length }})
      </el-button>
    </div>

    <el-table
      :data="filteredCourses"
      v-loading="store.loading"
      @selection-change="(rows) => selectedIds = rows.map(r => r.id)"
      stripe
    >
      <el-table-column type="selection" width="45" />
      <el-table-column prop="name" label="课程名称" min-width="140">
        <template #default="{ row }">
          <span class="course-link" @click="handleEdit(row)">{{ row.name }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="teacher" label="教师" width="100" />
      <el-table-column label="上课时间" width="180">
        <template #default="{ row }">
          {{ weekDayLabel(row.dayOfWeek) }} 第{{ row.periodStart }}-{{ row.periodEnd }}节
        </template>
      </el-table-column>
      <el-table-column label="周数" width="140">
        <template #default="{ row }">
          第{{ row.weekStart }}-{{ row.weekEnd }}周 · {{ weekTypeLabel[row.weekType] || row.weekType }}
        </template>
      </el-table-column>
      <el-table-column label="类型" width="80">
        <template #default="{ row }">{{ courseTypeLabel[row.courseType] || '-' }}</template>
      </el-table-column>
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <el-button size="small" @click="handleEdit(row)">编辑</el-button>
          <el-button size="small" type="danger" @click="store.removeCourse(row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<style scoped>
.list-view { }
.list-toolbar {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
}
.course-link {
  color: var(--el-color-primary);
  cursor: pointer;
  font-weight: 500;
}
.course-link:hover { text-decoration: underline; }
</style>
```

- [ ] **Step 3: 提交**

```bash
git add frontend/src/components/course/WeekSelector.vue frontend/src/components/course/CourseListView.vue
git commit -m "feat(course): 创建列表视图 + 周选择器"
```

---

### Task 15: 创建 PeriodSettingPanel 组件

**Files:**
- Create: `frontend/src/components/course/PeriodSettingPanel.vue`

**Interfaces:**
- Props: `visible` (Boolean)
- Emits: `update:visible`
- Consumes: `useCourseStore` (Task 11)

- [ ] **Step 1: 创建 PeriodSettingPanel**

`frontend/src/components/course/PeriodSettingPanel.vue`:
```vue
<script setup>
import { ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useCourseStore } from '@/stores/course'

const props = defineProps({ visible: { type: Boolean, default: false } })
const emit = defineEmits(['update:visible'])

const store = useCourseStore()
const periods = ref([])

watch(() => props.visible, async (val) => {
  if (val) {
    await store.fetchPeriodSettings()
    periods.value = store.periodSettings.map(p => ({
      periodNumber: p.periodNumber,
      startTime: p.startTime,
      endTime: p.endTime,
      label: p.label || '',
    }))
  }
})

function addPeriod() {
  const maxNum = periods.value.length > 0 ? Math.max(...periods.value.map(p => p.periodNumber)) : 0
  periods.value.push({ periodNumber: maxNum + 1, startTime: '08:00', endTime: '08:45', label: `第${maxNum + 1}节` })
}

function removePeriod(index) {
  periods.value.splice(index, 1)
}

async function handleSave() {
  try {
    await store.savePeriodSettings(periods.value)
    ElMessage.success('节次设置已保存')
    emit('update:visible', false)
  } catch {
    ElMessage.error('保存失败')
  }
}

async function handleReset() {
  try {
    await ElMessageBox.confirm('将恢复为默认 12 节模板，当前设置将被覆盖。确定？', '确认重置', { type: 'warning' })
    await store.resetToDefault()
    periods.value = store.periodSettings.map(p => ({
      periodNumber: p.periodNumber,
      startTime: p.startTime,
      endTime: p.endTime,
      label: p.label || '',
    }))
    ElMessage.success('已恢复默认模板')
  } catch { /* 取消 */ }
}
</script>

<template>
  <el-drawer
    :model-value="visible"
    @update:model-value="$emit('update:visible', $event)"
    title="节次设置"
    size="420px"
  >
    <div class="period-list">
      <div v-for="(p, idx) in periods" :key="idx" class="period-row">
        <span class="period-num">{{ p.periodNumber }}</span>
        <el-time-picker v-model="p.startTime" format="HH:mm" value-format="HH:mm" placeholder="开始" size="small" style="width: 110px" />
        <span class="dash">—</span>
        <el-time-picker v-model="p.endTime" format="HH:mm" value-format="HH:mm" placeholder="结束" size="small" style="width: 110px" />
        <el-input v-model="p.label" placeholder="标签" size="small" style="width: 70px" />
        <el-button :icon="'Delete'" circle size="small" type="danger" plain @click="removePeriod(idx)" />
      </div>
    </div>

    <div style="margin-top: 16px; display: flex; gap: 8px">
      <el-button @click="addPeriod">+ 添加节次</el-button>
      <el-button type="warning" plain @click="handleReset">恢复默认</el-button>
    </div>

    <template #footer>
      <el-button @click="$emit('update:visible', false)">取消</el-button>
      <el-button type="primary" @click="handleSave">保存设置</el-button>
    </template>
  </el-drawer>
</template>

<style scoped>
.period-list { display: flex; flex-direction: column; gap: 8px; }
.period-row {
  display: flex;
  align-items: center;
  gap: 6px;
}
.period-num {
  width: 28px;
  text-align: center;
  font-weight: 600;
  font-size: 14px;
}
.dash { color: var(--el-text-color-secondary); }
</style>
```

- [ ] **Step 2: 提交**

```bash
git add frontend/src/components/course/PeriodSettingPanel.vue
git commit -m "feat(course): 创建 PeriodSettingPanel（节次编辑抽屉 + 恢复默认）"
```

---

### Task 16: 组装 Course.vue 主页面

**Files:**
- Modify: `frontend/src/views/Course.vue` — 替换空骨架为完整页面
- Modify: `backend/youshu-web/src/main/java/com/youshu/YoushuApplication.java` — 确认 `@MapperScan` 扫描 youshu-course

**Interfaces:**
- Consumes: 所有子组件 (Tasks 12-15), `useCourseStore` (Task 11)

- [ ] **Step 1: 检查 MapperScan 配置**

读取 `YoushuApplication.java`，确认已有 `@MapperScan("com.youshu.**.mapper")`。如果没有，添加：
```java
@MapperScan("com.youshu.**.mapper")
```

- [ ] **Step 2: 替换 Course.vue**

`frontend/src/views/Course.vue` — 替换全部内容：
```vue
<script setup>
import { ref, onMounted, computed } from 'vue'
import { useCourseStore } from '@/stores/course'
import CourseGridView from '@/components/course/CourseGridView.vue'
import CourseListView from '@/components/course/CourseListView.vue'
import CourseEditDialog from '@/components/course/CourseEditDialog.vue'
import PeriodSettingPanel from '@/components/course/PeriodSettingPanel.vue'
import WeekSelector from '@/components/course/WeekSelector.vue'

const store = useCourseStore()

const dialogVisible = ref(false)
const editingCourse = ref(null)
const periodPanelVisible = ref(false)

// 学期选项：自动计算 + 前 4 年 + 后 2 年
const semesterOptions = computed(() => {
  const options = []
  const now = new Date()
  const baseYear = now.getMonth() >= 8 ? now.getFullYear() : now.getFullYear() - 1
  for (let y = baseYear - 2; y <= baseYear + 2; y++) {
    options.push({ label: `${y}-${y + 1} 第1学期`, value: `${y}-${y + 1}-1` })
    options.push({ label: `${y}-${y + 1} 第2学期`, value: `${y}-${y + 1}-2` })
  }
  return options
})

const isCurrentSemester = (sem) => sem === store.currentSemester

onMounted(async () => {
  await Promise.all([store.fetchCourses(), store.fetchPeriodSettings()])
})

function handleAddCourse() {
  editingCourse.value = null
  dialogVisible.value = true
}

function handleEditCourse(course) {
  editingCourse.value = course
  dialogVisible.value = true
}

function handleSaved() {
  store.fetchCourses()
}

function handleSemesterChange(sem) {
  store.setSemester(sem)
}
</script>

<template>
  <div class="course-page">
    <!-- 顶部工具栏 -->
    <div class="toolbar">
      <div class="toolbar-left">
        <h2 class="page-title">📅 课程表</h2>
        <!-- 学期选择 -->
        <el-select
          :model-value="store.currentSemester"
          @change="handleSemesterChange"
          style="width: 200px"
        >
          <el-option
            v-for="opt in semesterOptions"
            :key="opt.value"
            :label="opt.label + (isCurrentSemester(opt.value) ? ' · 当前学期' : '')"
            :value="opt.value"
          />
        </el-select>
      </div>

      <div class="toolbar-center">
        <WeekSelector />
      </div>

      <div class="toolbar-right">
        <el-button @click="periodPanelVisible = true">⚙ 节次设置</el-button>
        <el-button type="primary" @click="handleAddCourse">+ 添加课程</el-button>
      </div>
    </div>

    <!-- Tab 切换 -->
    <el-tabs v-model="store.activeView" class="view-tabs">
      <el-tab-pane label="网格视图" name="grid">
        <CourseGridView @edit-course="handleEditCourse" />
      </el-tab-pane>
      <el-tab-pane label="列表视图" name="list">
        <CourseListView @edit-course="handleEditCourse" />
      </el-tab-pane>
    </el-tabs>

    <!-- 编辑弹窗 -->
    <CourseEditDialog
      v-model:visible="dialogVisible"
      :course="editingCourse"
      @saved="handleSaved"
    />

    <!-- 节次设置抽屉 -->
    <PeriodSettingPanel v-model:visible="periodPanelVisible" />
  </div>
</template>

<style scoped>
.course-page {
  padding: 0;
}

.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
  flex-wrap: wrap;
  gap: 12px;
}

.toolbar-left {
  display: flex;
  align-items: center;
  gap: 16px;
}

.toolbar-center {
  display: flex;
  align-items: center;
}

.toolbar-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

.page-title {
  font-size: 1.5rem;
  font-weight: 600;
  margin: 0;
  white-space: nowrap;
}

.view-tabs {
  margin-top: 8px;
}
</style>
```

- [ ] **Step 3: 提交**

```bash
git add frontend/src/views/Course.vue
git commit -m "feat(course): 组装 Course.vue 主页面（网格/列表/弹窗/节次面板）"
```

---

### Task 17: 全链路联调验证

**Files:**
- None (验证 + bug fix)

**Interfaces:**
- Consumes: 所有已完成的后端和前端的课程模块代码

- [ ] **Step 1: 启动后端服务**

```bash
cd backend && mvn spring-boot:run -pl youshu-web -am
```
Expected: 服务启动在 8080 端口，Swagger 可访问 `http://localhost:8080/doc.html`

- [ ] **Step 2: 通过 Knife4j 验证所有课程接口**

在 `http://localhost:8080/doc.html` 中：
1. 先获取 Token（调用登录接口）
2. 测试 POST `/api/v1/courses` 创建课程
3. 测试 GET `/api/v1/courses?semester=2026-2027-1` 查询列表
4. 测试 GET `/api/v1/courses/{id}` 查询详情
5. 测试 PUT `/api/v1/courses/{id}` 更新课程
6. 测试 GET `/api/v1/courses/today` 今日课程
7. 测试 GET `/api/v1/period-settings?semester=2026-2027-1` 节次懒初始化
8. 测试 DELETE `/api/v1/courses/batch` 批量删除

预期：全部返回 200 + 正确数据

- [ ] **Step 3: 启动前端并手动走通全流程**

```bash
cd frontend && npm run dev
```

验证流程：
1. 登录 → 进入课程表页面
2. 看到空状态引导
3. 点击「添加课程」→ 填写表单 → 保存
4. 课程卡片出现在网格视图对应位置
5. 点击课程卡片 → 编辑弹窗 → 修改保存
6. 切换到列表视图 → 看到课程表格
7. 点击「节次设置」→ 修改节次 → 保存
8. 切换学期 → 新学期的空状态
9. 切换周数 → 课程过滤正确

- [ ] **Step 4: 修复联调中发现的 bug**

根据测试结果修复任何问题。

- [ ] **Step 5: 运行全部测试确保无回归**

```bash
cd backend && mvn test -pl youshu-web -am -q
```
Expected: 全部通过

- [ ] **Step 6: 最终提交**

```bash
git add -A
git commit -m "feat(course): 联调验证完成 — 课程表模块完整可用"
```

---

## 验证清单

完成所有任务后，验证以下场景：

- [ ] 新用户登录 → 进入课程表 → 节次自动初始化 12 节
- [ ] 添加课程 → 网格视图正确显示颜色 + 位置 + 合并节次
- [ ] 编辑课程 → 弹窗预填数据，修改后保存
- [ ] 删除课程 → 弹窗快捷删除，列表批量删除
- [ ] 切换周数 → 课程根据单双周 + 周范围正确过滤
- [ ] 切换学期 → 课程 + 节次各自独立
- [ ] 时间冲突 → 弹窗显示冲突提示
- [ ] 用户隔离 → 用户 A 看不到用户 B 的课程
- [ ] 全部集成测试通过
