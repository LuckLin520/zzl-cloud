package com.zzl.paytest.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 订阅详情。
 */
@Data
public class SubscriptionDetailVO {

    @Schema(description = "本地订阅号")
    private String subscriptionNo;

    @Schema(description = "PayPal 订阅 ID")
    private String subscriptionId;

    @Schema(description = "PayPal 套餐 ID")
    private String planId;

    @Schema(description = "本地套餐标识：MONTHLY / DAILY_TEST")
    private String planCode;

    @Schema(description = "订阅状态")
    private String status;

    @Schema(description = "订阅状态描述")
    private String statusDesc;

    @Schema(description = "付款人邮箱")
    private String payerEmail;

    @Schema(description = "付款人姓名")
    private String payerName;

    @Schema(description = "付款人 PayPal 账号 ID")
    private String payerId;

    @Schema(description = "币种")
    private String currency;

    @Schema(description = "最近一期扣款总额（gross）")
    private BigDecimal grossAmount;

    @Schema(description = "最近一期 PayPal 手续费（fee）")
    private BigDecimal feeAmount;

    @Schema(description = "最近一期卖家实收净额（net）")
    private BigDecimal netAmount;

    @Schema(description = "已同步的每期扣款流水，按扣款时间倒序")
    private List<SubscriptionTxnVO> transactions;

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

    @Schema(description = "本地记录创建时间")
    private LocalDateTime createTime;
}
