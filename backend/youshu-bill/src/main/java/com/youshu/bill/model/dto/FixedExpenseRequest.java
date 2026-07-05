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
