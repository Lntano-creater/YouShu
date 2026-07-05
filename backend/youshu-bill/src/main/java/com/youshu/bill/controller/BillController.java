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
