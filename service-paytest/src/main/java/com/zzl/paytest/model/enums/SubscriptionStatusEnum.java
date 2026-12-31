package com.zzl.paytest.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 订阅状态，与 PayPal 侧 subscription.status 取值一致。
 */
@Getter
@AllArgsConstructor
public enum SubscriptionStatusEnum {

    /** 已创建，等待买家在弹窗中授权 */
    APPROVAL_PENDING("APPROVAL_PENDING", "待买家授权"),

    /** 买家已授权，PayPal 尚未激活 */
    APPROVED("APPROVED", "已授权待激活"),

    /** 生效中，会按周期自动扣款 */
    ACTIVE("ACTIVE", "生效中"),

    /** 已暂停（通常因连续扣款失败） */
    SUSPENDED("SUSPENDED", "已暂停"),

    /** 已取消 */
    CANCELLED("CANCELLED", "已取消"),

    /** 已过期（付满 total_cycles 或授权超时） */
    EXPIRED("EXPIRED", "已过期"),
    ;

    private final String code;

    private final String desc;
}
