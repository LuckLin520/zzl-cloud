package com.zzl.geo.platform.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "管理员更新计费商品入参（仅传入的字段会更新）")
public class UpdateProductDTO {

    @Schema(description = "单价（元/次），0 为免费")
    @DecimalMin(value = "0", message = "单价不能为负")
    private BigDecimal price;

    @Schema(description = "状态：1 上架 / 0 下架（下架后该接口不计费但仍可调用）")
    private Integer enabled;

    @Schema(description = "中文名")
    @Size(max = 64)
    private String nameZh;

    @Schema(description = "英文名")
    @Size(max = 64)
    private String nameEn;

    @Schema(description = "中文描述")
    @Size(max = 256)
    private String descZh;

    @Schema(description = "英文描述")
    @Size(max = 256)
    private String descEn;

    @Schema(description = "排序值（小在前）")
    private Integer sort;
}
