package com.zzl.paytest.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 订阅套餐信息，来自 PayPal 侧 Plan，供订阅页展示。
 */
@Data
public class SubPlanVO {

    @Schema(description = "本地套餐标识：MONTHLY / DAILY_TEST")
    private String code;

    @Schema(description = "PayPal 套餐 ID")
    private String planId;

    @Schema(description = "套餐名称")
    private String name;

    @Schema(description = "套餐状态")
    private String status;

    @Schema(description = "周期单价")
    private String price;

    @Schema(description = "币种")
    private String currency;

    @Schema(description = "计费周期单位")
    private String intervalUnit;

    @Schema(description = "计费周期数量")
    private Integer intervalCount;

    @Schema(description = "周期中文描述，如「每月」")
    private String cycleLabel;
}
