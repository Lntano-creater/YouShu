package com.youshu.bill.model.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 账单视图
 */
@Data
@Builder
public class BillVO {

    private Long id;
    private Long userId;
    private BigDecimal amount;
    private Long categoryId;
    private String categoryName;
    private String categoryIcon;
    private String categoryColor;
    private LocalDate date;
    private String remark;
    private String billType;
    private String tags;
    private String source;
    private Long fixedExpenseId;
    private LocalDateTime createdAt;
}
