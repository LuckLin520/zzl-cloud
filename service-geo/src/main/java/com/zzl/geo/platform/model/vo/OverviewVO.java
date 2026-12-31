package com.zzl.geo.platform.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "控制台概览")
public class OverviewVO {

    @Schema(description = "余额（元）")
    private BigDecimal balance;

    @Schema(description = "今日调用次数")
    private Long todayCalls;

    @Schema(description = "今日消费（元）")
    private BigDecimal todayCost;

    @Schema(description = "累计调用次数")
    private Long totalCalls;

    @Schema(description = "累计消费（元）")
    private BigDecimal totalCost;

    @Schema(description = "API Key 数量")
    private Long keyCount;
}
