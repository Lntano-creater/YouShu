package com.youshu.bill.service;

import com.youshu.bill.model.dto.FixedExpenseRequest;
import com.youshu.bill.model.dto.FixedExpenseVO;

import java.util.List;

/**
 * 固定支出服务接口
 */
public interface FixedExpenseService {

    List<FixedExpenseVO> listFixedExpenses();

    FixedExpenseVO createFixedExpense(FixedExpenseRequest request);

    FixedExpenseVO updateFixedExpense(Long id, FixedExpenseRequest request);

    FixedExpenseVO toggleFixedExpense(Long id);

    void deleteFixedExpense(Long id);
}
