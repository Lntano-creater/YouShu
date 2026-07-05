package com.youshu.bill.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.youshu.bill.model.dto.BillRequest;
import com.youshu.bill.model.dto.BillVO;

/**
 * 账单服务接口
 */
public interface BillService {

    /** 分页查询账单列表，按月/分类筛选 */
    Page<BillVO> listBills(String month, Long categoryId, int page, int pageSize);

    /** 创建账单 */
    BillVO createBill(BillRequest request);

    /** 更新账单（仅手动来源） */
    BillVO updateBill(Long id, BillRequest request);

    /** 删除账单 */
    void deleteBill(Long id);
}
