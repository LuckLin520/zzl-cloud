package com.zzl.paytest.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订阅单期扣款流水。
 */
@Data
public class SubscriptionTxnVO {

    @Schema(description = "PayPal 交易 ID")
    private String transactionId;

    @Schema(description = "交易状态")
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

    @Schema(description = "扣款完成时间")
    private LocalDateTime payTime;
}
