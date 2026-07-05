package com.youshu.bill.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.plugins.pagination.PageDTO;
import com.youshu.bill.entity.Bill;
import com.youshu.bill.entity.Category;
import com.youshu.bill.mapper.BillMapper;
import com.youshu.bill.mapper.CategoryMapper;
import com.youshu.bill.model.dto.BillRequest;
import com.youshu.bill.model.dto.BillVO;
import com.youshu.bill.service.BillService;
import com.youshu.common.exception.BusinessException;
import com.youshu.security.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class BillServiceImpl implements BillService {

    private final BillMapper billMapper;
    private final CategoryMapper categoryMapper;

    @Override
    public Page<BillVO> listBills(String month, Long categoryId, int page, int pageSize) {
        Long userId = UserContext.getUserId();
        LambdaQueryWrapper<Bill> wrapper = new LambdaQueryWrapper<Bill>()
                .eq(Bill::getUserId, userId)
                .eq(Bill::getBillType, "EXPENSE");

        if (month != null && month.matches("\\d{4}-\\d{2}")) {
            LocalDate start = LocalDate.parse(month + "-01");
            LocalDate end = start.plusMonths(1);
            wrapper.ge(Bill::getDate, start).lt(Bill::getDate, end);
        }

        if (categoryId != null) {
            wrapper.eq(Bill::getCategoryId, categoryId);
        }

        wrapper.orderByDesc(Bill::getDate).orderByDesc(Bill::getCreatedAt);

        Page<Bill> result = billMapper.selectPage(PageDTO.of(page, pageSize), wrapper);

        List<BillVO> vos = result.getRecords().stream()
                .map(this::toVO)
                .collect(Collectors.toList());

        Page<BillVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        voPage.setRecords(vos);
        return voPage;
    }

    @Override
    @Transactional
    public BillVO createBill(BillRequest request) {
        Long userId = UserContext.getUserId();
        Bill bill = new Bill();
        bill.setUserId(userId);
        bill.setAmount(request.getAmount());
        bill.setCategoryId(request.getCategoryId());
        bill.setDate(request.getDate() != null ? request.getDate() : LocalDate.now());
        bill.setRemark(request.getRemark());
        bill.setTags(request.getTags());
        bill.setBillType("EXPENSE");
        bill.setSource("MANUAL");
        bill.setCreatedAt(LocalDateTime.now());

        billMapper.insert(bill);
        log.info("账单创建: userId={}, billId={}, amount={}", userId, bill.getId(), bill.getAmount());
        return toVO(bill);
    }

    @Override
    @Transactional
    public BillVO updateBill(Long id, BillRequest request) {
        Bill bill = getOwnedBill(id);
        if ("AUTO".equals(bill.getSource())) {
            throw new BusinessException("自动生成的账单不能修改金额和分类");
        }

        bill.setAmount(request.getAmount());
        bill.setCategoryId(request.getCategoryId());
        if (request.getDate() != null) bill.setDate(request.getDate());
        bill.setRemark(request.getRemark());
        bill.setTags(request.getTags());

        billMapper.updateById(bill);
        return toVO(bill);
    }

    @Override
    @Transactional
    public void deleteBill(Long id) {
        Bill bill = getOwnedBill(id);
        billMapper.deleteById(id);
        log.info("账单删除: billId={}", id);
    }

    private Bill getOwnedBill(Long id) {
        Long userId = UserContext.getUserId();
        Bill bill = billMapper.selectById(id);
        if (bill == null) {
            throw new BusinessException(404, "账单不存在");
        }
        if (!bill.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权访问该账单");
        }
        return bill;
    }

    private BillVO toVO(Bill bill) {
        Category category = categoryMapper.selectById(bill.getCategoryId());
        return BillVO.builder()
                .id(bill.getId())
                .userId(bill.getUserId())
                .amount(bill.getAmount())
                .categoryId(bill.getCategoryId())
                .categoryName(category != null ? category.getName() : "未分类")
                .categoryIcon(category != null ? category.getIcon() : "📦")
                .categoryColor(category != null ? category.getColor() : "#95A5A6")
                .date(bill.getDate())
                .remark(bill.getRemark())
                .billType(bill.getBillType())
                .tags(bill.getTags())
                .source(bill.getSource())
                .fixedExpenseId(bill.getFixedExpenseId())
                .createdAt(bill.getCreatedAt())
                .build();
    }
}
