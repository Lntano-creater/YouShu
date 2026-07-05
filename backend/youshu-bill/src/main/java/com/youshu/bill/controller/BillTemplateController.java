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
