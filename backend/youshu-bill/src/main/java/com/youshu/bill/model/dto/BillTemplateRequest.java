package com.youshu.bill.model.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 快速记账模板创建请求
 */
@Data
public class BillTemplateRequest {

    @NotBlank(message = "模板名称不能为空")
    @Size(max = 50, message = "模板名称不能超过 50 字")
    private String name;

    @NotNull(message = "金额不能为空")
    @DecimalMin(value = "0.01", message = "金额必须大于 0")
    private BigDecimal amount;

    @NotNull(message = "分类不能为空")
    private Long categoryId;
}
