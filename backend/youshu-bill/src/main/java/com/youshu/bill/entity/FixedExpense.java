package com.youshu.bill.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 固定支出实体
 */
@Data
@TableName("`fixed_expense`")
public class FixedExpense {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属用户 */
    private Long userId;

    /** 金额 */
    private BigDecimal amount;

    /** 分类 ID */
    private Long categoryId;

    /** 名称，如"话费" */
    private String name;

    /** 每月几号生成 */
    private Integer dayOfMonth;

    /** 是否启用 */
    private Boolean isActive;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private LocalDateTime createdAt;
}
