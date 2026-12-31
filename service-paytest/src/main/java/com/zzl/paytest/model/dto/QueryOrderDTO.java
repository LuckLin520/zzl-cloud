package com.zzl.paytest.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 查询订单入参，orderNo 与 paypalOrderId 至少传一个。
 */
@Data
public class QueryOrderDTO {

    @Schema(description = "本地订单号")
    private String orderNo;

    @Schema(description = "PayPal 订单 ID（弹窗支付时前端的 orderID）")
    private String paypalOrderId;

    @Schema(description = "为 true 时顺带向 PayPal 拉取最新状态并回写本地")
    private Boolean syncFromPaypal = Boolean.FALSE;
}
