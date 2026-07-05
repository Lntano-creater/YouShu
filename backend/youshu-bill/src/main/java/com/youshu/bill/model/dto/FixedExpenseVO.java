package com.youshu.bill.model.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 固定支出视图
 */
@Data
@Builder
public class FixedExpenseVO {

    private Long id;
    private BigDecimal amount;
    private Long categoryId;
    private String categoryName;
    private String categoryIcon;
    private String name;
    private Integer dayOfMonth;
    private Boolean isActive;
    private String remark;
    private LocalDateTime createdAt;
}
