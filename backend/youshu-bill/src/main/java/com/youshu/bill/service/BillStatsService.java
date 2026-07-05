package com.youshu.bill.service;

import com.youshu.bill.model.dto.BillStatsVO;

/**
 * 统计服务接口
 */
public interface BillStatsService {

    /** 获取月统计 */
    BillStatsVO getMonthStats(String yearMonth);

    /** 获取周统计 */
    BillStatsVO getWeekStats(String dateStr);
}
