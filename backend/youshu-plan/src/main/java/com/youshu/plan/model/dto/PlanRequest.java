package com.youshu.plan.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 计划创建/更新请求
 */
@Data
public class PlanRequest {

    @NotBlank(message = "标题不能为空")
    @Size(max = 200, message = "标题不能超过 200 字")
    private String title;

    @Size(max = 2000, message = "描述不能超过 2000 字")
    private String description;

    @NotNull(message = "截止日期不能为空")
    private LocalDateTime deadline;

    @NotBlank(message = "重要性不能为空")
    private String importance;

    private String status;

    private Long courseId;

    private String relationType;

    private Float estimatedHours;

    /** 子任务列表（创建时可选） */
    private List<SubTaskTitle> subtasks;

    @Data
    public static class SubTaskTitle {
        @NotBlank(message = "子任务标题不能为空")
        @Size(max = 200)
        private String title;
    }
}
