package com.zzl.paytest.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 下单结果。
 */
@Data
public class CreateOrderVO {

    @Schema(description = "本地订单号")
    private String orderNo;

    @Schema(description = "PayPal 订单 ID，前端作为 PayPal 按钮 createOrder 的返回值")
    private String paypalOrderId;

    @Schema(description = "订单状态")
    private String status;

    @Schema(description = "订单状态描述")
    private String statusDesc;

    @Schema(description = "币种")
    private String currency;

    @Schema(description = "交易总额（gross）")
    private BigDecimal grossAmount;

    @Schema(description = "下单时间")
    private LocalDateTime createTime;
}
