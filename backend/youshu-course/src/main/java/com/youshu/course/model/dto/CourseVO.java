package com.youshu.course.model.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 课程返回视图
 */
@Data
@Builder
public class CourseVO {

    private Long id;
    private Long userId;
    private String name;
    private String teacher;
    private String location;
    private List<Integer> dayOfWeek;
    private Integer periodStart;
    private Integer periodEnd;
    private Integer weekStart;
    private Integer weekEnd;
    private String weekType;
    private String color;
    private String courseType;
    private String semester;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** 冲突课程列表（创建/编辑时如有时间冲突则填充） */
    private List<CourseVO> conflicts;
}
