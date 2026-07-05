package com.youshu.course.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.youshu.course.entity.PeriodSetting;
import com.youshu.course.mapper.PeriodSettingMapper;
import com.youshu.course.model.dto.PeriodSettingBatchUpdateRequest;
import com.youshu.course.model.dto.PeriodSettingDTO;
import com.youshu.course.service.PeriodSettingService;
import com.youshu.security.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 节次设置服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PeriodSettingServiceImpl implements PeriodSettingService {

    private final PeriodSettingMapper periodSettingMapper;

    /** 默认 12 节模板: {periodNumber, startHour, startMinute, endHour, endMinute} */
    private static final int[][] DEFAULT_PERIODS = {
        {1,  8, 0,  8,45},  {2,  8,55,  9,40},
        {3, 10, 0, 10,45},  {4, 10,55, 11,40},
        {5, 14, 0, 14,45},  {6, 14,55, 15,40},
        {7, 16, 0, 16,45},  {8, 16,55, 17,40},
        {9, 19, 0, 19,45},  {10,19,55, 20,40},
        {11,20,50, 21,35},  {12,21,45, 22,30},
    };

    @Override
    public List<PeriodSettingDTO> getOrInit(String semester) {
        Long userId = UserContext.getUserId();

        List<PeriodSetting> settings = periodSettingMapper.selectList(
                new LambdaQueryWrapper<PeriodSetting>()
                        .eq(PeriodSetting::getUserId, userId)
                        .eq(PeriodSetting::getSemester, semester)
                        .orderByAsc(PeriodSetting::getPeriodNumber)
        );

        if (settings.isEmpty()) {
            settings = createDefaultSettings(userId, semester);
            log.info("懒初始化节次设置: userId={}, semester={}, count={}", userId, semester, settings.size());
        }

        return settings.stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public List<PeriodSettingDTO> updateSettings(PeriodSettingBatchUpdateRequest request) {
        Long userId = UserContext.getUserId();
        String semester = request.getSemester();

        // 删除旧数据
        periodSettingMapper.delete(
                new LambdaQueryWrapper<PeriodSetting>()
                        .eq(PeriodSetting::getUserId, userId)
                        .eq(PeriodSetting::getSemester, semester)
        );

        // 写入新数据
        List<PeriodSetting> settings = new ArrayList<>();
        for (PeriodSettingDTO dto : request.getPeriods()) {
            PeriodSetting setting = new PeriodSetting();
            setting.setUserId(userId);
            setting.setSemester(semester);
            setting.setPeriodNumber(dto.getPeriodNumber());
            setting.setStartTime(dto.getStartTime());
            setting.setEndTime(dto.getEndTime());
            setting.setLabel(dto.getLabel());
            settings.add(setting);
            periodSettingMapper.insert(setting);
        }

        log.info("节次设置更新成功: userId={}, semester={}, count={}", userId, semester, settings.size());
        return settings.stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public List<PeriodSettingDTO> resetToDefault(String semester) {
        Long userId = UserContext.getUserId();

        // 删除旧数据
        periodSettingMapper.delete(
                new LambdaQueryWrapper<PeriodSetting>()
                        .eq(PeriodSetting::getUserId, userId)
                        .eq(PeriodSetting::getSemester, semester)
        );

        // 创建默认模板
        List<PeriodSetting> settings = createDefaultSettings(userId, semester);
        log.info("节次设置重置为默认: userId={}, semester={}", userId, semester);
        return settings.stream().map(this::toDTO).collect(Collectors.toList());
    }

    // ========== 私有方法 ==========

    private List<PeriodSetting> createDefaultSettings(Long userId, String semester) {
        List<PeriodSetting> settings = new ArrayList<>();
        for (int[] p : DEFAULT_PERIODS) {
            PeriodSetting setting = new PeriodSetting();
            setting.setUserId(userId);
            setting.setSemester(semester);
            setting.setPeriodNumber(p[0]);
            setting.setStartTime(LocalTime.of(p[1], p[2]));
            setting.setEndTime(LocalTime.of(p[3], p[4]));
            setting.setLabel("第" + p[0] + "节");
            periodSettingMapper.insert(setting);
            settings.add(setting);
        }
        return settings;
    }

    private PeriodSettingDTO toDTO(PeriodSetting setting) {
        PeriodSettingDTO dto = new PeriodSettingDTO();
        dto.setPeriodNumber(setting.getPeriodNumber());
        dto.setStartTime(setting.getStartTime());
        dto.setEndTime(setting.getEndTime());
        dto.setLabel(setting.getLabel());
        return dto;
    }
}
