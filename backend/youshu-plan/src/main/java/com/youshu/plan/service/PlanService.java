package com.youshu.plan.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.youshu.plan.model.dto.PlanRequest;
import com.youshu.plan.model.dto.PlanVO;

import java.util.List;

/**
 * 计划服务接口
 */
public interface PlanService {

    /** 查询看板列表（不含已归档），按 importance + isOverdue + deadline 排序 */
    List<PlanVO> listPlans();

    /** 查询单条计划 */
    PlanVO getPlan(Long id);

    /** 创建计划 */
    PlanVO createPlan(PlanRequest request);

    /** 更新计划 */
    PlanVO updatePlan(Long id, PlanRequest request);

    /** 删除计划（级联删除子任务） */
    void deletePlan(Long id);

    /** 更新计划状态 */
    PlanVO updateStatus(Long id, String status);

    /** 归档单个计划（仅 DONE 状态） */
    void archivePlan(Long id);

    /** 一键归档全部 DONE 计划 */
    int archiveAllDone();

    /** 取消归档（状态变为 TODO） */
    PlanVO unarchivePlan(Long id);

    /** 已归档列表（分页） */
    Page<PlanVO> listArchived(int page, int pageSize);
}
