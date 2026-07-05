package com.youshu.plan.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.plugins.pagination.PageDTO;
import com.youshu.common.exception.BusinessException;
import com.youshu.course.model.dto.CourseVO;
import com.youshu.course.service.CourseService;
import com.youshu.plan.entity.Plan;
import com.youshu.plan.entity.SubTask;
import com.youshu.plan.mapper.PlanMapper;
import com.youshu.plan.mapper.SubTaskMapper;
import com.youshu.plan.model.dto.PlanRequest;
import com.youshu.plan.model.dto.PlanVO;
import com.youshu.plan.model.dto.SubTaskVO;
import com.youshu.plan.service.PlanService;
import com.youshu.security.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 计划服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlanServiceImpl implements PlanService {

    private final PlanMapper planMapper;
    private final SubTaskMapper subTaskMapper;
    private final CourseService courseService;

    @Override
    public List<PlanVO> listPlans() {
        Long userId = UserContext.getUserId();
        List<Plan> plans = planMapper.selectList(
                new LambdaQueryWrapper<Plan>()
                        .eq(Plan::getUserId, userId)
                        .eq(Plan::getIsArchived, false)
        );

        List<PlanVO> vos = plans.stream()
                .map(this::toVO)
                .collect(Collectors.toList());

        // 排序：importance 优先级 → isOverdue → deadline ASC
        vos.sort(Comparator
                .comparing(PlanVO::getImportance, (a, b) -> importanceRank(a) - importanceRank(b))
                .thenComparing(PlanVO::getIsOverdue, Comparator.reverseOrder())
                .thenComparing(PlanVO::getDeadline, Comparator.nullsLast(Comparator.naturalOrder()))
        );

        return vos;
    }

    @Override
    public PlanVO getPlan(Long id) {
        Plan plan = getOwnedPlan(id);
        return toVO(plan);
    }

    @Override
    @Transactional
    public PlanVO createPlan(PlanRequest request) {
        Long userId = UserContext.getUserId();

        Plan plan = new Plan();
        plan.setUserId(userId);
        fillPlanFromRequest(plan, request);
        plan.setIsArchived(false);
        plan.setCreatedAt(LocalDateTime.now());

        planMapper.insert(plan);

        // 创建时一并创建子任务
        if (request.getSubtasks() != null && !request.getSubtasks().isEmpty()) {
            createSubtasks(plan.getId(), request.getSubtasks());
        }

        log.info("计划创建成功: userId={}, planId={}, title={}", userId, plan.getId(), plan.getTitle());
        return toVO(plan);
    }

    @Override
    @Transactional
    public PlanVO updatePlan(Long id, PlanRequest request) {
        Plan plan = getOwnedPlan(id);
        fillPlanFromRequest(plan, request);

        planMapper.updateById(plan);

        log.info("计划更新成功: planId={}, title={}", id, plan.getTitle());
        return toVO(plan);
    }

    @Override
    @Transactional
    public void deletePlan(Long id) {
        Plan plan = getOwnedPlan(id);

        // 级联删除子任务
        subTaskMapper.delete(new LambdaQueryWrapper<SubTask>()
                .eq(SubTask::getPlanId, id));

        planMapper.deleteById(id);
        log.info("计划删除成功: planId={}", id);
    }

    @Override
    @Transactional
    public PlanVO updateStatus(Long id, String status) {
        Plan plan = getOwnedPlan(id);
        plan.setStatus(status);

        if ("DONE".equals(status)) {
            plan.setCompletedAt(LocalDateTime.now());
        } else {
            plan.setCompletedAt(null);
        }

        planMapper.updateById(plan);
        log.info("计划状态更新: planId={}, status={}", id, status);
        return toVO(plan);
    }

    @Override
    @Transactional
    public void archivePlan(Long id) {
        Plan plan = getOwnedPlan(id);
        if (!"DONE".equals(plan.getStatus())) {
            throw new BusinessException("只有已完成的任务才能归档");
        }
        plan.setIsArchived(true);
        planMapper.updateById(plan);
    }

    @Override
    @Transactional
    public int archiveAllDone() {
        Long userId = UserContext.getUserId();
        List<Plan> donePlans = planMapper.selectList(
                new LambdaQueryWrapper<Plan>()
                        .eq(Plan::getUserId, userId)
                        .eq(Plan::getStatus, "DONE")
                        .eq(Plan::getIsArchived, false)
        );

        for (Plan plan : donePlans) {
            plan.setIsArchived(true);
            planMapper.updateById(plan);
        }
        log.info("一键归档: userId={}, count={}", userId, donePlans.size());
        return donePlans.size();
    }

    @Override
    @Transactional
    public PlanVO unarchivePlan(Long id) {
        Plan plan = getOwnedPlan(id);
        if (!plan.getIsArchived()) {
            throw new BusinessException("该计划未归档");
        }
        plan.setIsArchived(false);
        plan.setStatus("TODO");
        plan.setCompletedAt(null);
        planMapper.updateById(plan);
        log.info("取消归档: planId={}", id);
        return toVO(plan);
    }

    @Override
    public Page<PlanVO> listArchived(int page, int pageSize) {
        Long userId = UserContext.getUserId();
        Page<Plan> result = planMapper.selectPage(
                PageDTO.of(page, pageSize),
                new LambdaQueryWrapper<Plan>()
                        .eq(Plan::getUserId, userId)
                        .eq(Plan::getIsArchived, true)
                        .orderByDesc(Plan::getCompletedAt)
        );

        List<PlanVO> vos = result.getRecords().stream()
                .map(this::toVO)
                .collect(Collectors.toList());

        Page<PlanVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        voPage.setRecords(vos);
        return voPage;
    }

    // ========== 私有方法 ==========

    private Plan getOwnedPlan(Long id) {
        Long userId = UserContext.getUserId();
        Plan plan = planMapper.selectById(id);
        if (plan == null) {
            throw new BusinessException(404, "计划不存在");
        }
        if (!plan.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权访问该计划");
        }
        return plan;
    }

    private void fillPlanFromRequest(Plan plan, PlanRequest request) {
        plan.setTitle(request.getTitle());
        plan.setDescription(request.getDescription());
        plan.setDeadline(request.getDeadline());
        plan.setImportance(StringUtils.hasText(request.getImportance())
                ? request.getImportance() : "NORMAL");
        plan.setStatus(StringUtils.hasText(request.getStatus())
                ? request.getStatus() : "TODO");
        plan.setCourseId(request.getCourseId());
        plan.setRelationType(request.getRelationType());
        plan.setEstimatedHours(request.getEstimatedHours());
    }

    private void createSubtasks(Long planId, List<PlanRequest.SubTaskTitle> titles) {
        for (int i = 0; i < titles.size(); i++) {
            SubTask st = new SubTask();
            st.setPlanId(planId);
            st.setTitle(titles.get(i).getTitle());
            st.setIsCompleted(false);
            st.setSortOrder(i + 1);
            st.setCreatedAt(LocalDateTime.now());
            subTaskMapper.insert(st);
        }
    }

    private PlanVO toVO(Plan plan) {
        List<SubTask> subtasks = subTaskMapper.selectList(
                new LambdaQueryWrapper<SubTask>()
                        .eq(SubTask::getPlanId, plan.getId())
                        .orderByAsc(SubTask::getSortOrder)
        );

        List<SubTaskVO> subTaskVOs = subtasks.stream()
                .map(st -> SubTaskVO.builder()
                        .id(st.getId())
                        .planId(st.getPlanId())
                        .title(st.getTitle())
                        .isCompleted(st.getIsCompleted())
                        .sortOrder(st.getSortOrder())
                        .createdAt(st.getCreatedAt())
                        .build())
                .collect(Collectors.toList());

        String courseName = null;
        if (plan.getCourseId() != null) {
            try {
                CourseVO course = courseService.getCourse(plan.getCourseId());
                if (course != null) {
                    courseName = course.getName();
                }
            } catch (Exception e) {
                // 课程已删除，courseId 保留但 name 为空
                courseName = null;
            }
        }

        boolean isOverdue = plan.getDeadline() != null
                && plan.getDeadline().isBefore(LocalDateTime.now())
                && !"DONE".equals(plan.getStatus());

        return PlanVO.builder()
                .id(plan.getId())
                .userId(plan.getUserId())
                .title(plan.getTitle())
                .description(plan.getDescription())
                .deadline(plan.getDeadline())
                .importance(plan.getImportance())
                .status(plan.getStatus())
                .isArchived(plan.getIsArchived())
                .courseId(plan.getCourseId())
                .courseName(courseName)
                .relationType(plan.getRelationType())
                .estimatedHours(plan.getEstimatedHours())
                .isOverdue(isOverdue)
                .subtasks(subTaskVOs)
                .completedAt(plan.getCompletedAt())
                .createdAt(plan.getCreatedAt())
                .build();
    }

    private static int importanceRank(String imp) {
        return switch (imp) {
            case "URGENT" -> 0;
            case "IMPORTANT" -> 1;
            default -> 2;
        };
    }
}
