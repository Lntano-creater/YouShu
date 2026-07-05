package com.youshu.bill.scheduler;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.youshu.bill.entity.Bill;
import com.youshu.bill.entity.FixedExpense;
import com.youshu.bill.mapper.BillMapper;
import com.youshu.bill.mapper.FixedExpenseMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 登录兜底 — 补生成本月遗漏的固定支出账单
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FixedExpenseLoginTrigger {

    private final FixedExpenseMapper fixedExpenseMapper;
    private final BillMapper billMapper;

    @Async
    @EventListener
    public void onLogin(AuthenticationSuccessEvent event) {
        Authentication auth = event.getAuthentication();
        Long userId = Long.parseLong(auth.getPrincipal().toString());

        // 检查本月是否有 AUTO 来源账单
        LocalDate monthStart = LocalDate.now().withDayOfMonth(1);
        Long autoCount = billMapper.selectCount(
                new LambdaQueryWrapper<Bill>()
                        .eq(Bill::getUserId, userId)
                        .eq(Bill::getSource, "AUTO")
                        .ge(Bill::getDate, monthStart)
        );

        if (autoCount > 0) {
            return;
        }

        // 补生成本月应有的固定支出账单
        var activeExpenses = fixedExpenseMapper.selectList(
                new LambdaQueryWrapper<FixedExpense>()
                        .eq(FixedExpense::getUserId, userId)
                        .eq(FixedExpense::getIsActive, true)
        );

        int generated = 0;
        int today = LocalDate.now().getDayOfMonth();

        for (FixedExpense fe : activeExpenses) {
            if (fe.getDayOfMonth() > today) continue;

            LocalDate genDate = LocalDate.now().withDayOfMonth(
                    Math.min(fe.getDayOfMonth(), LocalDate.now().lengthOfMonth()));

            Long exists = billMapper.selectCount(
                    new LambdaQueryWrapper<Bill>()
                            .eq(Bill::getUserId, userId)
                            .eq(Bill::getFixedExpenseId, fe.getId())
                            .eq(Bill::getDate, genDate)
            );

            if (exists == 0) {
                Bill bill = new Bill();
                bill.setUserId(userId);
                bill.setAmount(fe.getAmount());
                bill.setCategoryId(fe.getCategoryId());
                bill.setDate(genDate);
                bill.setRemark(fe.getRemark());
                bill.setBillType("EXPENSE");
                bill.setSource("AUTO");
                bill.setFixedExpenseId(fe.getId());
                bill.setCreatedAt(LocalDateTime.now());

                billMapper.insert(bill);
                generated++;
            }
        }

        if (generated > 0) {
            log.info("登录兜底补生成固定支出: userId={}, count={}", userId, generated);
        }
    }
}
