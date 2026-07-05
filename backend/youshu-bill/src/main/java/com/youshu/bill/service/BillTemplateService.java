package com.youshu.bill.service;

import com.youshu.bill.model.dto.BillTemplateRequest;
import com.youshu.bill.model.dto.BillTemplateVO;

import java.util.List;

/**
 * 快速记账模板服务接口
 */
public interface BillTemplateService {

    /** 获取模板列表（手动模板 + 自动推荐融合） */
    List<BillTemplateVO> listTemplates();

    /** 保存为手动模板 */
    BillTemplateVO createTemplate(BillTemplateRequest request);

    /** 删除手动模板 */
    void deleteTemplate(Long id);
}
