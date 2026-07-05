package com.youshu.bill.service;

import com.youshu.bill.model.dto.CategoryRequest;
import com.youshu.bill.model.dto.CategoryVO;

import java.util.List;

/**
 * 分类服务接口
 */
public interface CategoryService {

    /** 获取分类列表（系统预设 + 用户自定义） */
    List<CategoryVO> listCategories();

    /** 创建自定义分类 */
    CategoryVO createCategory(CategoryRequest request);

    /** 更新分类 */
    CategoryVO updateCategory(Long id, CategoryRequest request);

    /** 删除自定义分类 */
    void deleteCategory(Long id);
}
