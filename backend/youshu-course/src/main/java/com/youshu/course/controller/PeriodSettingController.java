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
