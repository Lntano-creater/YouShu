package com.youshu.course.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.youshu.course.model.dto.CourseRequest;
import com.youshu.course.model.dto.CourseVO;

import java.util.List;

/**
 * 课程服务接口
 */
public interface CourseService {

    /** 分页查询当前用户课程 */
    Page<CourseVO> listCourses(String semester, String keyword, int page, int pageSize);

    /** 查询单条课程 */
    CourseVO getCourse(Long id);

    /** 新增课程 */
    CourseVO createCourse(CourseRequest request);

    /** 更新课程 */
    CourseVO updateCourse(Long id, CourseRequest request);

    /** 删除课程 */
    void deleteCourse(Long id);

    /** 批量删除 */
    void batchDelete(List<Long> ids);

    /** 今日课程 */
    List<CourseVO> getTodayCourses();
}
