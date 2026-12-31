package com.zzl.paytest.service;

import com.zzl.paytest.model.dto.QuerySubscriptionDTO;
import com.zzl.paytest.model.dto.SubscriptionActionDTO;
import com.zzl.paytest.model.dto.SyncSubscriptionDTO;
import com.zzl.paytest.model.vo.SubSdkConfigVO;
import com.zzl.paytest.model.vo.SubscriptionDetailVO;

import java.util.List;

/**
 * PayPal 测试订阅服务。
 */
public interface PayTestSubscriptionService {

    /**
     * 获取订阅页所需的前端配置（clientId、订阅版 JS SDK 地址、可选套餐）。
     */
    SubSdkConfigVO getSdkConfig();

    /**
     * 按 PayPal 订阅 ID 拉取最新状态并落库，本地无记录时新建。
     */
    SubscriptionDetailVO syncSubscription(SyncSubscriptionDTO dto);

    /**
     * 查询订阅详情，可选顺带向 PayPal 同步。
     */
    SubscriptionDetailVO getSubscription(QuerySubscriptionDTO dto);

    /**
     * 暂停订阅：暂停期间不再扣款，可通过 {@link #activateSubscription} 恢复。
     */
    SubscriptionDetailVO suspendSubscription(SubscriptionActionDTO dto);

    /**
     * 恢复被暂停的订阅。
     */
    SubscriptionDetailVO activateSubscription(SubscriptionActionDTO dto);

    /**
     * 取消订阅：终态，取消后无法恢复。
     */
    SubscriptionDetailVO cancelSubscription(SubscriptionActionDTO dto);

    /**
     * 查询最近订阅列表。
     */
    List<SubscriptionDetailVO> listSubscriptions(Integer limit);
}
