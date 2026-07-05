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
