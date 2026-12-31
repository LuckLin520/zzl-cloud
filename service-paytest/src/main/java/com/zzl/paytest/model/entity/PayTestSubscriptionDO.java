package com.zzl.paytest.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.zzl.commonbase.model.BaseDO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * PayPal 测试订阅。
 * <p>
 * 一条记录对应一个 PayPal 订阅（subscription_id 以 I- 开头），金额与下次扣款时间由 PayPal 侧维护，
 * 本地靠 syncFromPaypal 拉取后覆盖，不自行推算。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("paytest_subscription")
public class PayTestSubscriptionDO extends BaseDO {

    @Schema(description = "本地订阅号")
    private String subscriptionNo;

    @Schema(description = "PayPal 订阅 ID（I- 开头）")
    private String subscriptionId;

    @Schema(description = "PayPal 套餐 ID（P- 开头）")
    private String planId;

    @Schema(description = "本地套餐标识：MONTHLY / DAILY_TEST")
    private String planCode;

    @Schema(description = "订阅状态")
    private String status;

    @Schema(description = "付款人邮箱，对应 PayPal subscriber.email_address")
    private String payerEmail;

    @Schema(description = "付款人姓名，对应 PayPal subscriber.name")
    private String payerName;

    @Schema(description = "付款人 PayPal 账号 ID，对应 PayPal subscriber.payer_id")
    private String payerId;

    @Schema(description = "币种")
    private String currency;

    @Schema(description = "最近一期扣款总额（gross）")
    private BigDecimal grossAmount;

    @Schema(description = "最近一期 PayPal 手续费（fee）")
    private BigDecimal feeAmount;

    @Schema(description = "最近一期卖家实收净额（net）")
    private BigDecimal netAmount;

    @Schema(description = "下次扣款时间")
    private LocalDateTime nextBillingTime;

    @Schema(description = "最近一期扣款时间")
    private LocalDateTime lastPaymentTime;

    @Schema(description = "累计扣款失败次数")
    private Integer failedPayments;

    @Schema(description = "订阅开始时间")
    private LocalDateTime startTime;

    @Schema(description = "最近一次同步 PayPal 的时间")
    private LocalDateTime lastSyncTime;

    @Schema(description = "备注")
    private String remark;
}
