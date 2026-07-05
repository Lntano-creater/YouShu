package com.youshu.course.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.plugins.pagination.PageDTO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.youshu.common.exception.BusinessException;
import com.youshu.course.entity.Course;
import com.youshu.course.mapper.CourseMapper;
import com.youshu.course.model.dto.CourseRequest;
import com.youshu.course.model.dto.CourseVO;
import com.youshu.course.service.CourseService;
import com.youshu.security.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 课程服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CourseServiceImpl implements CourseService {

    private final CourseMapper courseMapper;
    private final ObjectMapper objectMapper;

    @Override
    public Page<CourseVO> listCourses(String semester, String keyword, int page, int pageSize) {
        Long userId = UserContext.getUserId();
        LambdaQueryWrapper<Course> wrapper = new LambdaQueryWrapper<Course>()
                .eq(Course::getUserId, userId)
                .eq(Course::getSemester, semester)
                .orderByDesc(Course::getCreatedAt);

        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w
                    .like(Course::getName, keyword)
                    .or()
                    .like(Course::getTeacher, keyword));
        }

        Page<Course> result = courseMapper.selectPage(PageDTO.of(page, pageSize), wrapper);
        List<CourseVO> vos = result.getRecords().stream()
                .map(this::toVO)
                .collect(Collectors.toList());

        Page<CourseVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        voPage.setRecords(vos);
        return voPage;
    }

    @Override
    public CourseVO getCourse(Long id) {
        Course course = getOwnedCourse(id);
        return toVO(course);
    }

    @Override
    @Transactional
    public CourseVO createCourse(CourseRequest request) {
        Long userId = UserContext.getUserId();

        Course course = new Course();
        course.setUserId(userId);
        fillCourseFromRequest(course, request);
        course.setCreatedAt(LocalDateTime.now());

        courseMapper.insert(course);

        List<CourseVO> conflicts = detectConflicts(course);

        CourseVO vo = toVO(course);
        vo.setConflicts(conflicts);

        log.info("课程创建成功: userId={}, courseId={}, name={}", userId, course.getId(), course.getName());
        return vo;
    }

    @Override
    @Transactional
    public CourseVO updateCourse(Long id, CourseRequest request) {
        Course course = getOwnedCourse(id);
        fillCourseFromRequest(course, request);

        courseMapper.updateById(course);

        List<CourseVO> conflicts = detectConflicts(course);

        CourseVO vo = toVO(course);
        vo.setConflicts(conflicts);

        log.info("课程更新成功: courseId={}, name={}", id, course.getName());
        return vo;
    }

    @Override
    @Transactional
    public void deleteCourse(Long id) {
        getOwnedCourse(id);
        courseMapper.deleteById(id);
        log.info("课程删除成功: courseId={}", id);
    }

    @Override
    @Transactional
    public void batchDelete(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        Long userId = UserContext.getUserId();

        List<Course> ownedCourses = courseMapper.selectList(
                new LambdaQueryWrapper<Course>()
                        .eq(Course::getUserId, userId)
                        .in(Course::getId, ids)
        );

        if (!ownedCourses.isEmpty()) {
            List<Long> ownedIds = ownedCourses.stream()
                    .map(Course::getId)
                    .collect(Collectors.toList());
            courseMapper.deleteBatchIds(ownedIds);
            log.info("批量删除课程成功: userId={}, count={}", userId, ownedIds.size());
        }
    }

    @Override
    public List<CourseVO> getTodayCourses() {
        Long userId = UserContext.getUserId();
        int todayDayOfWeek = LocalDate.now().getDayOfWeek().getValue();

        List<Course> allCourses = courseMapper.selectList(
                new LambdaQueryWrapper<Course>()
                        .eq(Course::getUserId, userId)
        );

        int currentWeek = 1;

        return allCourses.stream()
                .filter(c -> isCourseOnDay(c, todayDayOfWeek))
                .filter(c -> isInWeekRange(c, currentWeek))
                .filter(c -> matchesWeekType(c, currentWeek))
                .map(this::toVO)
                .collect(Collectors.toList());
    }

    // ========== 私有方法 ==========

    private Course getOwnedCourse(Long id) {
        Long userId = UserContext.getUserId();
        Course course = courseMapper.selectById(id);
        if (course == null) {
            throw new BusinessException(404, "课程不存在");
        }
        if (!course.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权访问该课程");
        }
        return course;
    }

    private void fillCourseFromRequest(Course course, CourseRequest request) {
        course.setName(request.getName());
        course.setTeacher(request.getTeacher());
        course.setLocation(request.getLocation());
        try {
            course.setDayOfWeek(objectMapper.writeValueAsString(request.getDayOfWeek()));
        } catch (Exception e) {
            throw new BusinessException("dayOfWeek 序列化失败");
        }
        course.setPeriodStart(request.getPeriodStart());
        course.setPeriodEnd(request.getPeriodEnd());
        course.setWeekStart(request.getWeekStart());
        course.setWeekEnd(request.getWeekEnd());
        course.setWeekType(request.getWeekType());
        course.setColor(StringUtils.hasText(request.getColor()) ? request.getColor() : "#4A90D9");
        course.setCourseType(request.getCourseType());
        course.setSemester(request.getSemester());
        course.setRemark(request.getRemark());
    }

    private CourseVO toVO(Course course) {
        List<Integer> dayOfWeekList = parseDayOfWeek(course.getDayOfWeek());
        return CourseVO.builder()
                .id(course.getId())
                .userId(course.getUserId())
                .name(course.getName())
                .teacher(course.getTeacher())
                .location(course.getLocation())
                .dayOfWeek(dayOfWeekList)
                .periodStart(course.getPeriodStart())
                .periodEnd(course.getPeriodEnd())
                .weekStart(course.getWeekStart())
                .weekEnd(course.getWeekEnd())
                .weekType(course.getWeekType())
                .color(course.getColor())
                .courseType(course.getCourseType())
                .semester(course.getSemester())
                .remark(course.getRemark())
                .createdAt(course.getCreatedAt())
                .updatedAt(course.getUpdatedAt())
                .build();
    }

    private List<Integer> parseDayOfWeek(String json) {
        if (!StringUtils.hasText(json)) {
            return new ArrayList<>();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<Integer>>() {});
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private List<CourseVO> detectConflicts(Course course) {
        Long userId = UserContext.getUserId();
        List<Integer> days = parseDayOfWeek(course.getDayOfWeek());

        List<Course> allCourses = courseMapper.selectList(
                new LambdaQueryWrapper<Course>()
                        .eq(Course::getUserId, userId)
                        .eq(Course::getSemester, course.getSemester())
        );

        return allCourses.stream()
                .filter(c -> !c.getId().equals(course.getId()))
                .filter(c -> hasDayOverlap(c, days))
                .filter(c -> hasPeriodOverlap(c, course))
                .filter(c -> hasWeekOverlap(c, course))
                .map(this::toVO)
                .collect(Collectors.toList());
    }

    private boolean hasDayOverlap(Course c, List<Integer> days) {
        List<Integer> cDays = parseDayOfWeek(c.getDayOfWeek());
        return cDays.stream().anyMatch(days::contains);
    }

    private boolean hasPeriodOverlap(Course a, Course b) {
        return a.getPeriodStart() <= b.getPeriodEnd() && a.getPeriodEnd() >= b.getPeriodStart();
    }

    private boolean hasWeekOverlap(Course a, Course b) {
        return a.getWeekStart() <= b.getWeekEnd() && a.getWeekEnd() >= b.getWeekStart();
    }

    private boolean isCourseOnDay(Course c, int dayOfWeek) {
        List<Integer> days = parseDayOfWeek(c.getDayOfWeek());
        return days.contains(dayOfWeek);
    }

    private boolean isInWeekRange(Course c, int currentWeek) {
        return currentWeek >= c.getWeekStart() && currentWeek <= c.getWeekEnd();
    }

    private boolean matchesWeekType(Course c, int currentWeek) {
        return switch (c.getWeekType()) {
            case "ODD" -> currentWeek % 2 == 1;
            case "EVEN" -> currentWeek % 2 == 0;
            default -> true;
        };
    }
}
