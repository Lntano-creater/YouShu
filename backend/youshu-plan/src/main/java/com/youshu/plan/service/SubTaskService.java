package com.youshu.plan.service;

import com.youshu.plan.model.dto.SubTaskVO;

/**
 * 子任务服务接口
 */
public interface SubTaskService {

    /** 添加子任务 */
    SubTaskVO addSubTask(Long planId, String title);

    /** 勾选/取消子任务 */
    SubTaskVO toggleSubTask(Long id);

    /** 更新子任务标题 */
    SubTaskVO updateSubTask(Long id, String title);

    /** 删除子任务 */
    void deleteSubTask(Long id);
}
