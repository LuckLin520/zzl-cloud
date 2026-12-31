package com.zzl.paytest.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zzl.paytest.model.entity.PayTestOrderDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 测试订单 Mapper。
 */
@Mapper
public interface PayTestOrderMapper extends BaseMapper<PayTestOrderDO> {
}
