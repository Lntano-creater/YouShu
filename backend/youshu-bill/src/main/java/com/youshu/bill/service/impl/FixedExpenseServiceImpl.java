package com.youshu.bill.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.youshu.bill.entity.Category;
import com.youshu.bill.entity.FixedExpense;
import com.youshu.bill.mapper.CategoryMapper;
import com.youshu.bill.mapper.FixedExpenseMapper;
import com.youshu.bill.model.dto.FixedExpenseRequest;
import com.youshu.bill.model.dto.FixedExpenseVO;
import com.youshu.bill.service.FixedExpenseService;
import com.youshu.common.exception.BusinessException;
import com.youshu.security.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class FixedExpenseServiceImpl implements FixedExpenseService {

    private final FixedExpenseMapper fixedExpenseMapper;
    private final CategoryMapper categoryMapper;

    @Override
    public List<FixedExpenseVO> listFixedExpenses() {
        Long userId = UserContext.getUserId();
        List<FixedExpense> list = fixedExpenseMapper.selectList(
                new LambdaQueryWrapper<FixedExpense>()
                        .eq(FixedExpense::getUserId, userId)
                        .orderByDesc(FixedExpense::getCreatedAt)
        );
        return list.stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public FixedExpenseVO createFixedExpense(FixedExpenseRequest request) {
        Long userId = UserContext.getUserId();
        FixedExpense fe = new FixedExpense();
        fe.setUserId(userId);
        fe.setAmount(request.getAmount());
        fe.setCategoryId(request.getCategoryId());
        fe.setName(request.getName());
        fe.setDayOfMonth(request.getDayOfMonth());
        fe.setIsActive(true);
        fe.setRemark(request.getRemark());

        fixedExpenseMapper.insert(fe);
        log.info("固定支出创建: userId={}, name={}, amount={}", userId, fe.getName(), fe.getAmount());
        return toVO(fe);
    }

    @Override
    @Transactional
    public FixedExpenseVO updateFixedExpense(Long id, FixedExpenseRequest request) {
        FixedExpense fe = getOwned(id);
        fe.setAmount(request.getAmount());
        fe.setCategoryId(request.getCategoryId());
        fe.setName(request.getName());
        fe.setDayOfMonth(request.getDayOfMonth());
        fe.setRemark(request.getRemark());

        fixedExpenseMapper.updateById(fe);
        return toVO(fe);
    }

    @Override
    @Transactional
    public FixedExpenseVO toggleFixedExpense(Long id) {
        FixedExpense fe = getOwned(id);
        fe.setIsActive(!fe.getIsActive());
        fixedExpenseMapper.updateById(fe);
        log.info("固定支出切换: id={}, isActive={}", id, fe.getIsActive());
        return toVO(fe);
    }

    @Override
    @Transactional
    public void deleteFixedExpense(Long id) {
        FixedExpense fe = getOwned(id);
        fixedExpenseMapper.deleteById(id);
        log.info("固定支出删除: id={}, name={}", id, fe.getName());
    }

    private FixedExpense getOwned(Long id) {
        Long userId = UserContext.getUserId();
        FixedExpense fe = fixedExpenseMapper.selectById(id);
        if (fe == null) {
            throw new BusinessException(404, "固定支出不存在");
        }
        if (!fe.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权访问该固定支出");
        }
        return fe;
    }

    private FixedExpenseVO toVO(FixedExpense fe) {
        Category category = categoryMapper.selectById(fe.getCategoryId());
        return FixedExpenseVO.builder()
                .id(fe.getId())
                .amount(fe.getAmount())
                .categoryId(fe.getCategoryId())
                .categoryName(category != null ? category.getName() : "未分类")
                .categoryIcon(category != null ? category.getIcon() : "📦")
                .name(fe.getName())
                .dayOfMonth(fe.getDayOfMonth())
                .isActive(fe.getIsActive())
                .remark(fe.getRemark())
                .createdAt(fe.getCreatedAt())
                .build();
    }
}
