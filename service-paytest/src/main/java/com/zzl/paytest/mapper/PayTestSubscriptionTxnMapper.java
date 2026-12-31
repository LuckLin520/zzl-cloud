package com.zzl.paytest.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zzl.paytest.model.entity.PayTestSubscriptionTxnDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 订阅扣款流水 Mapper。
 */
@Mapper
public interface PayTestSubscriptionTxnMapper extends BaseMapper<PayTestSubscriptionTxnDO> {
}
