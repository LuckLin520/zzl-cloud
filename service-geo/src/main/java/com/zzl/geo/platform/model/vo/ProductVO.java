package com.zzl.geo.platform.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "计费商品（开放 API 定价）")
public class ProductVO {

    private Long id;

    @Schema(description = "商品编码", example = "ip.lookup")
    private String code;

    private String method;

    @Schema(description = "接口路径", example = "/ip/lookup")
    private String path;

    private String nameZh;

    private String nameEn;

    private String descZh;

    private String descEn;

    @Schema(description = "单价（元/次）")
    private BigDecimal price;

    @Schema(description = "1 上架 / 0 下架")
    private Integer enabled;

    private Integer sort;
}
