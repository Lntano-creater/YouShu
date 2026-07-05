package com.youshu.course.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.youshu.course.entity.Course;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CourseMapper extends BaseMapper<Course> {
}
