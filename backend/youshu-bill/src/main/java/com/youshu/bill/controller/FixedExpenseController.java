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
