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
