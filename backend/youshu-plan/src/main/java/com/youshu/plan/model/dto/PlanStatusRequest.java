package com.youshu.plan.model.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 计划状态变更请求
 */
@Data
public class PlanStatusRequest {

    @NotBlank(message = "状态不能为空")
    private String status;
}
