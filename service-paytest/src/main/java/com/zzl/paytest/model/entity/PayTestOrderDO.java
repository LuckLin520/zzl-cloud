package com.zzl.paytest.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.zzl.commonbase.model.BaseDO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * PayPal 测试订单。
 * <p>
 * 一个订单走完「本地落单 CREATED → 买家批准 APPROVED → 捕获完成 COMPLETED」三个阶段，
 * paypal_order_id 由 PayPal 建单接口返回，capture_id 是真正扣款产生的凭证。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("paytest_order")
public class PayTestOrderDO extends BaseDO {

    @Schema(description = "本地订单号")
    private String orderNo;

    @Schema(description = "PayPal 订单 ID（弹窗支付时前端的 orderID）")
    private String paypalOrderId;

    @Schema(description = "订单状态：CREATED/APPROVED/COMPLETED/FAILED/CANCELLED")
    private String status;

    @Schema(description = "币种")
    private String currency;

    @Schema(description = "商品小计")
    private BigDecimal itemTotal;

    @Schema(description = "优惠金额")
    private BigDecimal discountFee;

    @Schema(description = "交易总额（gross）= 商品小计 - 优惠")
    private BigDecimal grossAmount;

    @Schema(description = "商品明细快照（JSON）")
    private String itemsJson;

    @Schema(description = "PayPal 付款人 ID")
    private String payerId;

    @Schema(description = "PayPal 付款人邮箱")
    private String payerEmail;

    @Schema(description = "PayPal 交易凭证 ID，订单侧取自 capture.id")
    private String transactionId;

    @Schema(description = "PayPal 手续费（fee），订单侧取自 capture.paypal_fee")
    private BigDecimal feeAmount;

    @Schema(description = "卖家实收净额")
    private BigDecimal netAmount;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "失败原因")
    private String failReason;

    @Schema(description = "支付完成时间")
    private LocalDateTime payTime;
}
