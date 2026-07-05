package com.youshu.plan.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 计划实体
 */
@Data
@TableName("`plan`")
public class Plan {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属用户 */
    private Long userId;

    /** 标题 */
    private String title;

    /** 描述（支持 Markdown） */
    private String description;

    /** 截止日期 */
    private LocalDateTime deadline;

    /** 重要性：URGENT/IMPORTANT/NORMAL */
    private String importance;

    /** 状态：TODO/IN_PROGRESS/DONE */
    private String status;

    /** 是否已归档 */
    private Boolean isArchived;

    /** 关联课程 ID */
    private Long courseId;

    /** 关联类型：HOMEWORK/EXAM/PROJECT/OTHER */
    private String relationType;

    /** 预计耗时（小时） */
    private Float estimatedHours;

    /** 完成时间 */
    private LocalDateTime completedAt;

    /** 创建时间 */
    private LocalDateTime createdAt;
}
