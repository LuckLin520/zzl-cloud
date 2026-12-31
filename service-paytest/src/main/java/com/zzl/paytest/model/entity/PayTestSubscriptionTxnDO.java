package com.zzl.paytest.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.zzl.commonbase.model.BaseDO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订阅每期扣款流水。
 * <p>
 * 每期扣款由 PayPal 主动发起，本地只有在同步时才拉到，因此以 transaction_id 做幂等 upsert。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("paytest_subscription_txn")
public class PayTestSubscriptionTxnDO extends BaseDO {

    @Schema(description = "PayPal 订阅 ID")
    private String subscriptionId;

    @Schema(description = "PayPal 交易 ID")
    private String transactionId;

    @Schema(description = "交易状态，扣款成功为 COMPLETED")
    private String status;

    @Schema(description = "扣款总额（gross）")
    private BigDecimal grossAmount;

    @Schema(description = "PayPal 手续费（fee）")
    private BigDecimal feeAmount;

    @Schema(description = "卖家实收净额（net）")
    private BigDecimal netAmount;

    @Schema(description = "币种")
    private String currency;

    @Schema(description = "付款人邮箱")
    private String payerEmail;

    @Schema(description = "付款人姓名")
    private String payerName;

    @Schema(description = "扣款完成时间，对应 PayPal transaction.time")
    private LocalDateTime payTime;
}
