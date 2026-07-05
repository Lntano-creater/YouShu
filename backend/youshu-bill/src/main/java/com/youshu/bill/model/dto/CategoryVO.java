package com.youshu.bill.model.dto;

import lombok.Builder;
import lombok.Data;

/**
 * 分类视图
 */
@Data
@Builder
public class CategoryVO {

    private Long id;
    private String name;
    private String icon;
    private String color;
    private Integer sortOrder;
    private Boolean isSystem;
}
