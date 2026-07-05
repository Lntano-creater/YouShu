package com.youshu.bill.model.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 账单统计视图
 */
@Data
@Builder
public class BillStatsVO {

    private BigDecimal totalExpense;
    private Integer totalCount;
    private BigDecimal avgDaily;
    private List<CategoryBreakdown> categoryBreakdown;
    private List<DailyTrend> dailyTrend;

    @Data
    @Builder
    public static class CategoryBreakdown {
        private Long categoryId;
        private String categoryName;
        private String icon;
        private String color;
        private BigDecimal amount;
        private Double percentage;
    }

    @Data
    @Builder
    public static class DailyTrend {
        private String date;
        private BigDecimal amount;
    }
}
