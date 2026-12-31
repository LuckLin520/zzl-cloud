package com.zzl.geo.platform.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Schema(description = "余额流水")
public class TxVO {

    private Long id;

    @Schema(description = "RECHARGE 充值 / GIFT 赠送 / CONSUME 消费 / ADJUST 调整")
    private String type;

    @Schema(description = "变动金额（正入负出）")
    private BigDecimal amount;

    @Schema(description = "变动后余额")
    private BigDecimal balanceAfter;

    private String remark;

    private LocalDateTime createTime;
}
