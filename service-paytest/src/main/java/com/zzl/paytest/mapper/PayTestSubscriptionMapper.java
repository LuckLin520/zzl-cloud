package com.zzl.paytest.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zzl.paytest.model.entity.PayTestSubscriptionDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 测试订阅 Mapper。
 */
@Mapper
public interface PayTestSubscriptionMapper extends BaseMapper<PayTestSubscriptionDO> {
}
