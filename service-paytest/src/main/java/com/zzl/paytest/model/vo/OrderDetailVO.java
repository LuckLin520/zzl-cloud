package com.zzl.paytest.model.vo;

import com.zzl.paytest.model.dto.OrderItemDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 订单详情：下单结果页与查询接口共用。
 */
@Data
public class OrderDetailVO {

    @Schema(description = "本地订单号")
    private String orderNo;

    @Schema(description = "PayPal 订单 ID")
    private String paypalOrderId;

    @Schema(description = "订单状态")
    private String status;

    @Schema(description = "订单状态描述")
    private String statusDesc;

    @Schema(description = "币种")
    private String currency;

    @Schema(description = "商品小计")
    private BigDecimal itemTotal;

    @Schema(description = "优惠金额")
    private BigDecimal discountFee;

    @Schema(description = "交易总额（gross）")
    private BigDecimal grossAmount;

    @Schema(description = "商品明细")
    private List<OrderItemDTO> items;

    @Schema(description = "PayPal 付款人 ID")
    private String payerId;

    @Schema(description = "PayPal 付款人邮箱")
    private String payerEmail;

    @Schema(description = "PayPal 交易凭证 ID，真正扣款凭证")
    private String transactionId;

    @Schema(description = "PayPal 手续费（fee）")
    private BigDecimal feeAmount;

    @Schema(description = "卖家实收净额")
    private BigDecimal netAmount;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "失败原因")
    private String failReason;

    @Schema(description = "支付完成时间")
    private LocalDateTime payTime;

    @Schema(description = "下单时间")
    private LocalDateTime createTime;
}
