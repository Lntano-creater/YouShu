package com.youshu.plan.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 子任务实体
 */
@Data
@TableName("`sub_task`")
public class SubTask {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属计划 */
    private Long planId;

    /** 子任务标题 */
    private String title;

    /** 是否完成 */
    private Boolean isCompleted;

    /** 排序序号 */
    private Integer sortOrder;

    /** 创建时间 */
    private LocalDateTime createdAt;
}
