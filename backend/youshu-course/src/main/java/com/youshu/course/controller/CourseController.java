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
