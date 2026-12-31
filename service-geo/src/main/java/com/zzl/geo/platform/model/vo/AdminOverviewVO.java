package com.zzl.geo.platform.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "管理端平台概览")
public class AdminOverviewVO {

    @Schema(description = "用户总数")
    private Long userCount;

    @Schema(description = "API Key 总数")
    private Long keyCount;

    @Schema(description = "今日调用次数")
    private Long todayCalls;

    @Schema(description = "今日消费（元，即今日收入）")
    private BigDecimal todayCost;

    @Schema(description = "累计消费（元，即累计收入）")
    private BigDecimal totalCost;

    @Schema(description = "累计充值（元）")
    private BigDecimal totalRecharge;
}
