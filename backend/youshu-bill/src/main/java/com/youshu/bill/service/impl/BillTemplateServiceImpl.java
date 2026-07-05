package com.youshu.bill.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.youshu.bill.entity.Bill;
import com.youshu.bill.entity.BillTemplate;
import com.youshu.bill.entity.Category;
import com.youshu.bill.mapper.BillMapper;
import com.youshu.bill.mapper.BillTemplateMapper;
import com.youshu.bill.mapper.CategoryMapper;
import com.youshu.bill.model.dto.BillTemplateRequest;
import com.youshu.bill.model.dto.BillTemplateVO;
import com.youshu.bill.service.BillTemplateService;
import com.youshu.common.exception.BusinessException;
import com.youshu.security.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class BillTemplateServiceImpl implements BillTemplateService {

    private final BillTemplateMapper billTemplateMapper;
    private final BillMapper billMapper;
    private final CategoryMapper categoryMapper;

    @Override
    public List<BillTemplateVO> listTemplates() {
        Long userId = UserContext.getUserId();
        List<BillTemplateVO> result = new ArrayList<>();

        // 1. 手动模板
        List<BillTemplate> manualTemplates = billTemplateMapper.selectList(
                new LambdaQueryWrapper<BillTemplate>()
                        .eq(BillTemplate::getUserId, userId)
                        .orderByAsc(BillTemplate::getSortOrder)
        );

        Set<String> seen = new HashSet<>();
        for (BillTemplate t : manualTemplates) {
            Category cat = categoryMapper.selectById(t.getCategoryId());
            result.add(BillTemplateVO.builder()
                    .id(t.getId())
                    .name(t.getName())
                    .amount(t.getAmount())
                    .categoryId(t.getCategoryId())
                    .categoryName(cat != null ? cat.getName() : "未分类")
                    .categoryIcon(cat != null ? cat.getIcon() : "📦")
                    .categoryColor(cat != null ? cat.getColor() : "#95A5A6")
                    .source("MANUAL")
                    .build());
            seen.add(t.getCategoryId() + ":" + t.getAmount().toString());
        }

        // 2. 自动推荐：最近 30 天高频 (amount, category_id) 组合 TOP 5
        LocalDate thirtyDaysAgo = LocalDate.now().minusDays(30);
        List<Bill> recentBills = billMapper.selectList(
                new LambdaQueryWrapper<Bill>()
                        .eq(Bill::getUserId, userId)
                        .eq(Bill::getBillType, "EXPENSE")
                        .ge(Bill::getDate, thirtyDaysAgo)
        );

        Map<String, Long> freqMap = recentBills.stream()
                .collect(Collectors.groupingBy(
                        b -> b.getCategoryId() + ":" + b.getAmount().toString(),
                        Collectors.counting()
                ));

        freqMap.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(5)
                .forEach(entry -> {
                    String key = entry.getKey();
                    if (seen.contains(key)) return;

                    String[] parts = key.split(":");
                    Long catId = Long.parseLong(parts[0]);
                    BigDecimal amt = new BigDecimal(parts[1]);

                    Category cat = categoryMapper.selectById(catId);
                    result.add(BillTemplateVO.builder()
                            .id(null)
                            .name(cat != null ? cat.getName() : "常用")
                            .amount(amt)
                            .categoryId(catId)
                            .categoryName(cat != null ? cat.getName() : "未分类")
                            .categoryIcon(cat != null ? cat.getIcon() : "📦")
                            .categoryColor(cat != null ? cat.getColor() : "#95A5A6")
                            .source("AUTO_RECOMMEND")
                            .build());
                });

        return result;
    }

    @Override
    @Transactional
    public BillTemplateVO createTemplate(BillTemplateRequest request) {
        Long userId = UserContext.getUserId();

        Long count = billTemplateMapper.selectCount(
                new LambdaQueryWrapper<BillTemplate>()
                        .eq(BillTemplate::getUserId, userId)
                        .eq(BillTemplate::getAmount, request.getAmount())
                        .eq(BillTemplate::getCategoryId, request.getCategoryId())
        );
        if (count > 0) {
            throw new BusinessException("该模板已存在");
        }

        BillTemplate t = new BillTemplate();
        t.setUserId(userId);
        t.setName(request.getName());
        t.setAmount(request.getAmount());
        t.setCategoryId(request.getCategoryId());
        t.setSortOrder(99);

        billTemplateMapper.insert(t);

        Category cat = categoryMapper.selectById(t.getCategoryId());
        return BillTemplateVO.builder()
                .id(t.getId())
                .name(t.getName())
                .amount(t.getAmount())
                .categoryId(t.getCategoryId())
                .categoryName(cat != null ? cat.getName() : "未分类")
                .categoryIcon(cat != null ? cat.getIcon() : "📦")
                .categoryColor(cat != null ? cat.getColor() : "#95A5A6")
                .source("MANUAL")
                .build();
    }

    @Override
    @Transactional
    public void deleteTemplate(Long id) {
        BillTemplate t = billTemplateMapper.selectById(id);
        if (t == null) {
            throw new BusinessException(404, "模板不存在");
        }
        Long userId = UserContext.getUserId();
        if (!t.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权操作此模板");
        }
        billTemplateMapper.deleteById(id);
    }
}
