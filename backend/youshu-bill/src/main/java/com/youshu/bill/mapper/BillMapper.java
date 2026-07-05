package com.youshu.bill.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.youshu.bill.entity.Bill;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface BillMapper extends BaseMapper<Bill> {
}
