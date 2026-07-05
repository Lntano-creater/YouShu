package com.youshu.plan.model.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 子任务视图
 */
@Data
@Builder
public class SubTaskVO {

    private Long id;
    private Long planId;
    private String title;
    private Boolean isCompleted;
    private Integer sortOrder;
    private LocalDateTime createdAt;
}
