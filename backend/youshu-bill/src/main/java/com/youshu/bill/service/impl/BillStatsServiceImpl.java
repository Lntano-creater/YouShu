package com.youshu.bill.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.youshu.bill.entity.Bill;
import com.youshu.bill.entity.Category;
import com.youshu.bill.mapper.BillMapper;
import com.youshu.bill.mapper.CategoryMapper;
import com.youshu.bill.model.dto.BillStatsVO;
import com.youshu.bill.service.BillStatsService;
import com.youshu.security.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BillStatsServiceImpl implements BillStatsService {

    private final BillMapper billMapper;
    private final CategoryMapper categoryMapper;

    @Override
    public BillStatsVO getMonthStats(String yearMonth) {
        Long userId = UserContext.getUserId();
        LocalDate start = LocalDate.parse(yearMonth + "-01");
        LocalDate end = start.plusMonths(1);
        List<Bill> bills = queryBillsBetween(userId, start, end);

        return buildStats(bills, start, end);
    }

    @Override
    public BillStatsVO getWeekStats(String dateStr) {
        Long userId = UserContext.getUserId();
        LocalDate date = LocalDate.parse(dateStr);
        LocalDate monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate sunday = monday.plusDays(6);
        List<Bill> bills = queryBillsBetween(userId, monday, sunday.plusDays(1));

        return buildStats(bills, monday, sunday.plusDays(1));
    }

    private List<Bill> queryBillsBetween(Long userId, LocalDate start, LocalDate end) {
        return billMapper.selectList(
                new LambdaQueryWrapper<Bill>()
                        .eq(Bill::getUserId, userId)
                        .eq(Bill::getBillType, "EXPENSE")
                        .ge(Bill::getDate, start)
                        .lt(Bill::getDate, end)
                        .orderByAsc(Bill::getDate)
        );
    }

    private BillStatsVO buildStats(List<Bill> bills, LocalDate start, LocalDate end) {
        BigDecimal totalExpense = bills.stream()
                .map(Bill::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        int days = (int) (end.toEpochDay() - start.toEpochDay());
        BigDecimal avgDaily = days > 0
                ? totalExpense.divide(BigDecimal.valueOf(days), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        // 分类占比
        Map<Long, BigDecimal> categorySums = bills.stream()
                .collect(Collectors.groupingBy(
                        Bill::getCategoryId,
                        Collectors.reducing(BigDecimal.ZERO, Bill::getAmount, BigDecimal::add)
                ));

        List<BillStatsVO.CategoryBreakdown> breakdowns = new ArrayList<>();
        BigDecimal finalTotal = totalExpense;
        categorySums.forEach((catId, sum) -> {
            Category cat = categoryMapper.selectById(catId);
            double pct = finalTotal.compareTo(BigDecimal.ZERO) > 0
                    ? sum.multiply(BigDecimal.valueOf(100)).divide(finalTotal, 1, RoundingMode.HALF_UP).doubleValue()
                    : 0;
            breakdowns.add(BillStatsVO.CategoryBreakdown.builder()
                    .categoryId(catId)
                    .categoryName(cat != null ? cat.getName() : "未分类")
                    .icon(cat != null ? cat.getIcon() : "📦")
                    .color(cat != null ? cat.getColor() : "#95A5A6")
                    .amount(sum)
                    .percentage(pct)
                    .build());
        });

        // 每日趋势
        Map<LocalDate, BigDecimal> dailySums = bills.stream()
                .collect(Collectors.groupingBy(
                        Bill::getDate,
                        Collectors.reducing(BigDecimal.ZERO, Bill::getAmount, BigDecimal::add)
                ));

        List<BillStatsVO.DailyTrend> trends = new ArrayList<>();
        for (LocalDate d = start; d.isBefore(end) && d.isBefore(LocalDate.now().plusDays(1)); d = d.plusDays(1)) {
            BigDecimal amt = dailySums.getOrDefault(d, BigDecimal.ZERO);
            trends.add(BillStatsVO.DailyTrend.builder()
                    .date(d.toString())
                    .amount(amt)
                    .build());
        }

        return BillStatsVO.builder()
                .totalExpense(totalExpense)
                .totalCount(bills.size())
                .avgDaily(avgDaily)
                .categoryBreakdown(breakdowns)
                .dailyTrend(trends)
                .build();
    }
}
