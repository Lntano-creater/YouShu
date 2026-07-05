package com.youshu.bill.scheduler;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.youshu.bill.entity.Bill;
import com.youshu.bill.entity.FixedExpense;
import com.youshu.bill.mapper.BillMapper;
import com.youshu.bill.mapper.FixedExpenseMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 固定支出定时生成 — 每天 00:10 执行
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FixedExpenseScheduler {

    private final FixedExpenseMapper fixedExpenseMapper;
    private final BillMapper billMapper;

    @Scheduled(cron = "0 10 0 * * ?")
    public void generateFixedBills() {
        log.info("固定支出定时任务开始");

        int today = LocalDate.now().getDayOfMonth();
        var list = fixedExpenseMapper.selectList(
                new LambdaQueryWrapper<FixedExpense>()
                        .eq(FixedExpense::getIsActive, true)
                        .eq(FixedExpense::getDayOfMonth, today)
        );

        int generated = 0;
        for (FixedExpense fe : list) {
            Long exists = billMapper.selectCount(
                    new LambdaQueryWrapper<Bill>()
                            .eq(Bill::getUserId, fe.getUserId())
                            .eq(Bill::getFixedExpenseId, fe.getId())
                            .eq(Bill::getDate, LocalDate.now())
            );

            if (exists == 0) {
                Bill bill = new Bill();
                bill.setUserId(fe.getUserId());
                bill.setAmount(fe.getAmount());
                bill.setCategoryId(fe.getCategoryId());
                bill.setDate(LocalDate.now());
                bill.setRemark(fe.getRemark());
                bill.setBillType("EXPENSE");
                bill.setSource("AUTO");
                bill.setFixedExpenseId(fe.getId());
                bill.setCreatedAt(LocalDateTime.now());

                billMapper.insert(bill);
                generated++;
            }
        }

        log.info("固定支出定时任务完成，生成 {} 条账单", generated);
    }
}
