package com.youshu.plan.model.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 计划视图（含子任务列表）
 */
@Data
@Builder
public class PlanVO {

    private Long id;
    private Long userId;
    private String title;
    private String description;
    private LocalDateTime deadline;
    private String importance;
    private String status;
    private Boolean isArchived;

    /** 关联课程 */
    private Long courseId;
    private String courseName;

    private String relationType;
    private Float estimatedHours;

    /** 是否超期：deadline < now && status != DONE */
    private Boolean isOverdue;

    /** 子任务列表 */
    private List<SubTaskVO> subtasks;

    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
}
