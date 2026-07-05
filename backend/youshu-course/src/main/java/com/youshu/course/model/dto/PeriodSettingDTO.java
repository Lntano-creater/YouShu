package com.youshu.course.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalTime;

/**
 * 单条节次设置
 */
@Data
public class PeriodSettingDTO {

    @NotNull(message = "节次编号不能为空")
    private Integer periodNumber;

    @NotNull(message = "开始时间不能为空")
    private LocalTime startTime;

    @NotNull(message = "结束时间不能为空")
    private LocalTime endTime;

    private String label;
}
