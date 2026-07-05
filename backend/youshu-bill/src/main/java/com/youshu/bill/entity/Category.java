package com.youshu.bill.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 分类实体
 */
@Data
@TableName("`category`")
public class Category {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属用户（NULL = 系统预设） */
    private Long userId;

    /** 分类名称 */
    private String name;

    /** 图标 */
    private String icon;

    /** 颜色 */
    private String color;

    /** 排序 */
    private Integer sortOrder;

    /** 是否为系统预设 */
    private Boolean isSystem;
}
