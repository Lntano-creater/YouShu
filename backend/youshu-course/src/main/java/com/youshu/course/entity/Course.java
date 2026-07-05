package com.youshu.course.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 课程实体
 */
@Data
@TableName("course")
public class Course {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属用户 */
    private Long userId;

    /** 课程名称 */
    private String name;

    /** 教师 */
    private String teacher;

    /** 上课地点 */
    private String location;

    /** 上课周几，JSON 数组字符串如 "[1,3,5]" */
    private String dayOfWeek;

    /** 起始节次 */
    private Integer periodStart;

    /** 结束节次 */
    private Integer periodEnd;

    /** 起始周 */
    private Integer weekStart;

    /** 结束周 */
    private Integer weekEnd;

    /** 每周/单周/双周：ALL/ODD/EVEN */
    private String weekType;

    /** 颜色标签 hex */
    private String color;

    /** 必修/选修/公选 */
    private String courseType;

    /** 学期 */
    private String semester;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;
}
