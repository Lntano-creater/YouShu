package com.youshu.bill.model.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 快速记账模板视图
 */
@Data
@Builder
public class BillTemplateVO {

    private Long id;
    private String name;
    private BigDecimal amount;
    private Long categoryId;
    private String categoryName;
    private String categoryIcon;
    private String categoryColor;
    private String source;  // MANUAL / AUTO_RECOMMEND
}
