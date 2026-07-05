package com.youshu.plan.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.youshu.common.exception.BusinessException;
import com.youshu.plan.entity.Plan;
import com.youshu.plan.entity.SubTask;
import com.youshu.plan.mapper.PlanMapper;
import com.youshu.plan.mapper.SubTaskMapper;
import com.youshu.plan.model.dto.SubTaskVO;
import com.youshu.plan.service.SubTaskService;
import com.youshu.security.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 子任务服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SubTaskServiceImpl implements SubTaskService {

    private final SubTaskMapper subTaskMapper;
    private final PlanMapper planMapper;

    @Override
    @Transactional
    public SubTaskVO addSubTask(Long planId, String title) {
        Plan plan = getOwnedPlan(planId);

        Long count = subTaskMapper.selectCount(
                new LambdaQueryWrapper<SubTask>().eq(SubTask::getPlanId, planId));

        SubTask st = new SubTask();
        st.setPlanId(planId);
        st.setTitle(title);
        st.setIsCompleted(false);
        st.setSortOrder(count.intValue() + 1);
        st.setCreatedAt(LocalDateTime.now());
        subTaskMapper.insert(st);

        log.info("子任务创建: planId={}, subTaskId={}", planId, st.getId());
        return SubTaskVO.builder()
                .id(st.getId()).planId(st.getPlanId())
                .title(st.getTitle()).isCompleted(st.getIsCompleted())
                .sortOrder(st.getSortOrder()).createdAt(st.getCreatedAt())
                .build();
    }

    @Override
    @Transactional
    public SubTaskVO toggleSubTask(Long id) {
        SubTask st = getOwnedSubTask(id);
        st.setIsCompleted(!st.getIsCompleted());
        subTaskMapper.updateById(st);
        return SubTaskVO.builder()
                .id(st.getId()).planId(st.getPlanId())
                .title(st.getTitle()).isCompleted(st.getIsCompleted())
                .sortOrder(st.getSortOrder()).createdAt(st.getCreatedAt())
                .build();
    }

    @Override
    @Transactional
    public SubTaskVO updateSubTask(Long id, String title) {
        SubTask st = getOwnedSubTask(id);
        st.setTitle(title);
        subTaskMapper.updateById(st);
        return SubTaskVO.builder()
                .id(st.getId()).planId(st.getPlanId())
                .title(st.getTitle()).isCompleted(st.getIsCompleted())
                .sortOrder(st.getSortOrder()).createdAt(st.getCreatedAt())
                .build();
    }

    @Override
    @Transactional
    public void deleteSubTask(Long id) {
        getOwnedSubTask(id);
        subTaskMapper.deleteById(id);
        log.info("子任务删除: subTaskId={}", id);
    }

    private SubTask getOwnedSubTask(Long id) {
        SubTask st = subTaskMapper.selectById(id);
        if (st == null) {
            throw new BusinessException(404, "子任务不存在");
        }
        // 验证子任务所属计划属于当前用户
        getOwnedPlan(st.getPlanId());
        return st;
    }

    private Plan getOwnedPlan(Long planId) {
        Long userId = UserContext.getUserId();
        Plan plan = planMapper.selectById(planId);
        if (plan == null) {
            throw new BusinessException(404, "计划不存在");
        }
        if (!plan.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权访问该计划");
        }
        return plan;
    }
}
