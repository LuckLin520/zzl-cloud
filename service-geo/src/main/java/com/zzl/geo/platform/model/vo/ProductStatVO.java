package com.zzl.geo.platform.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "按接口统计")
public class ProductStatVO {

    @Schema(description = "商品编码")
    private String productCode;

    @Schema(description = "调用次数")
    private Long calls;

    @Schema(description = "消费金额（元）")
    private BigDecimal cost;
}
