package com.youshu.course.model.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 新增/编辑课程请求体
 */
@Data
public class CourseRequest {

    @NotBlank(message = "课程名称不能为空")
    @Size(max = 100, message = "课程名称不能超过 100 字")
    private String name;

    @Size(max = 50, message = "教师名不能超过 50 字")
    private String teacher;

    @Size(max = 100, message = "地点不能超过 100 字")
    private String location;

    @NotEmpty(message = "请选择上课周几")
    private List<Integer> dayOfWeek;

    @NotNull(message = "请选择起始节次")
    @Min(value = 1, message = "起始节次最小为 1")
    @Max(value = 12, message = "起始节次最大为 12")
    private Integer periodStart;

    @NotNull(message = "请选择结束节次")
    @Min(value = 1, message = "结束节次最小为 1")
    @Max(value = 12, message = "结束节次最大为 12")
    private Integer periodEnd;

    @NotNull(message = "请填写起始周")
    @Min(value = 1, message = "起始周最小为 1")
    @Max(value = 20, message = "起始周最大为 20")
    private Integer weekStart;

    @NotNull(message = "请填写结束周")
    @Min(value = 1, message = "结束周最小为 1")
    @Max(value = 20, message = "结束周最大为 20")
    private Integer weekEnd;

    @NotBlank(message = "请选择单双周类型")
    private String weekType;

    private String color;

    private String courseType;

    @NotBlank(message = "学期不能为空")
    private String semester;

    @Size(max = 200, message = "备注不能超过 200 字")
    private String remark;
}
