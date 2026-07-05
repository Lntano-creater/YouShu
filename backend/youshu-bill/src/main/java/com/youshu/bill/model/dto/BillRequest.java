package com.youshu.bill.model.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 账单创建/更新请求
 */
@Data
public class BillRequest {

    @NotNull(message = "金额不能为空")
    @DecimalMin(value = "0.01", message = "金额必须大于 0")
    private BigDecimal amount;

    @NotNull(message = "分类不能为空")
    private Long categoryId;

    private LocalDate date;

    @Size(max = 200, message = "备注不能超过 200 字")
    private String remark;

    private String tags;

    /** 保存为快速记账模板 */
    private Boolean saveAsTemplate;
}
