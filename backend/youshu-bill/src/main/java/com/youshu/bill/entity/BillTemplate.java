package com.youshu.bill.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 快速记账模板实体
 */
@Data
@TableName("`bill_template`")
public class BillTemplate {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属用户 */
    private Long userId;

    /** 模板名称 */
    private String name;

    /** 默认金额 */
    private BigDecimal amount;

    /** 分类 ID */
    private Long categoryId;

    /** 排序序号 */
    private Integer sortOrder;

    /** 创建时间 */
    private LocalDateTime createdAt;
}
