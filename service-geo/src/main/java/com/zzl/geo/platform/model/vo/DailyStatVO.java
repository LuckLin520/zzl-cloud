package com.zzl.geo.platform.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "按日调用统计")
public class DailyStatVO {

    @Schema(description = "日期（yyyy-MM-dd）")
    private String day;

    @Schema(description = "调用次数")
    private Long calls;

    @Schema(description = "成功次数")
    private Long successCalls;

    @Schema(description = "消费金额（元）")
    private BigDecimal cost;
}
