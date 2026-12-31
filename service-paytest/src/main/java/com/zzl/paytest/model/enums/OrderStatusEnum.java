package com.zzl.paytest.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 测试订单状态。
 */
@Getter
@AllArgsConstructor
public enum OrderStatusEnum {

    /** 本地已落单，等待买家在 PayPal 收银台批准 */
    CREATED("CREATED", "待支付"),

    /** 买家已批准，尚未扣款（PayPal 侧 APPROVED） */
    APPROVED("APPROVED", "已批准待捕获"),

    /** 已捕获，钱已扣（PayPal 侧 COMPLETED） */
    COMPLETED("COMPLETED", "支付成功"),

    /** 捕获失败或 PayPal 返回异常 */
    FAILED("FAILED", "支付失败"),

    /** 买家在收银台取消 */
    CANCELLED("CANCELLED", "已取消"),
    ;

    private final String code;

    private final String desc;
}
