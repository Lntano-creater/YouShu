package com.youshu.bill.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.youshu.bill.entity.Category;
import com.youshu.bill.mapper.CategoryMapper;
import com.youshu.bill.model.dto.CategoryRequest;
import com.youshu.bill.model.dto.CategoryVO;
import com.youshu.bill.service.CategoryService;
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
public class CategoryServiceImpl implements CategoryService {

    private final CategoryMapper categoryMapper;

    @Override
    public List<CategoryVO> listCategories() {
        Long userId = UserContext.getUserId();
        List<Category> categories = categoryMapper.selectList(
                new LambdaQueryWrapper<Category>()
                        .and(w -> w.isNull(Category::getUserId).or().eq(Category::getUserId, userId))
                        .orderByAsc(Category::getSortOrder)
        );

        return categories.stream()
                .map(c -> CategoryVO.builder()
                        .id(c.getId())
                        .name(c.getName())
                        .icon(c.getIcon())
                        .color(c.getColor())
                        .sortOrder(c.getSortOrder())
                        .isSystem(c.getIsSystem())
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public CategoryVO createCategory(CategoryRequest request) {
        Long userId = UserContext.getUserId();
        Category category = new Category();
        category.setUserId(userId);
        category.setName(request.getName());
        category.setIcon(request.getIcon());
        category.setColor(request.getColor());
        category.setSortOrder(99);
        category.setIsSystem(false);

        categoryMapper.insert(category);
        log.info("自定义分类创建: userId={}, name={}", userId, request.getName());

        return CategoryVO.builder()
                .id(category.getId())
                .name(category.getName())
                .icon(category.getIcon())
                .color(category.getColor())
                .sortOrder(category.getSortOrder())
                .isSystem(category.getIsSystem())
                .build();
    }

    @Override
    @Transactional
    public CategoryVO updateCategory(Long id, CategoryRequest request) {
        Category category = getOwnedCategory(id);
        if (category.getIsSystem()) {
            throw new BusinessException("系统预设分类不能修改");
        }

        category.setName(request.getName());
        category.setIcon(request.getIcon());
        category.setColor(request.getColor());
        categoryMapper.updateById(category);

        return CategoryVO.builder()
                .id(category.getId())
                .name(category.getName())
                .icon(category.getIcon())
                .color(category.getColor())
                .sortOrder(category.getSortOrder())
                .isSystem(category.getIsSystem())
                .build();
    }

    @Override
    @Transactional
    public void deleteCategory(Long id) {
        Category category = getOwnedCategory(id);
        if (category.getIsSystem()) {
            throw new BusinessException("系统预设分类不能删除");
        }
        categoryMapper.deleteById(id);
        log.info("自定义分类删除: id={}, name={}", id, category.getName());
    }

    private Category getOwnedCategory(Long id) {
        Long userId = UserContext.getUserId();
        Category category = categoryMapper.selectById(id);
        if (category == null) {
            throw new BusinessException(404, "分类不存在");
        }
        if (category.getUserId() != null && !category.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权访问该分类");
        }
        return category;
    }
}
