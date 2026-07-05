package com.youshu.bill.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 账单记录实体
 */
@Data
@TableName("`bill`")
public class Bill {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属用户 */
    private Long userId;

    /** 金额 */
    private BigDecimal amount;

    /** 分类 ID */
    private Long categoryId;

    /** 日期 */
    private LocalDate date;

    /** 备注 */
    private String remark;

    /** 类型：EXPENSE / INCOME */
    private String billType;

    /** 自定义标签（JSON 数组字符串） */
    private String tags;

    /** 来源：MANUAL / AUTO */
    private String source;

    /** 关联的固定支出 ID（自动生成时） */
    private Long fixedExpenseId;

    /** 创建时间 */
    private LocalDateTime createdAt;
}
