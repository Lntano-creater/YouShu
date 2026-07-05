package com.youshu.course.service;

import com.youshu.course.model.dto.PeriodSettingBatchUpdateRequest;
import com.youshu.course.model.dto.PeriodSettingDTO;

import java.util.List;

/**
 * 节次设置服务接口
 */
public interface PeriodSettingService {

    /** 获取或懒初始化当前学期的节次设置 */
    List<PeriodSettingDTO> getOrInit(String semester);

    /** 批量更新节次（替换式） */
    List<PeriodSettingDTO> updateSettings(PeriodSettingBatchUpdateRequest request);

    /** 恢复默认 12 节模板 */
    List<PeriodSettingDTO> resetToDefault(String semester);
}
