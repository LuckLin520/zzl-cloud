package com.zzl.geo.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 城市查询入参。
 */
@Data
@Schema(description = "城市查询入参")
public class CityQueryDTO {

    @Schema(description = "国家 ISO2 编码（与 stateCode 至少传一个）", example = "CN")
    private String countryCode;

    @Schema(description = "州省代码（配合 countryCode 使用）", example = "GD")
    private String stateCode;

    @Schema(description = "关键字（名称模糊匹配）", example = "Shen")
    private String keyword;

    @Schema(description = "语言代码，传入后返回 localizedName（如 zh-CN / ja / fr）", example = "zh-CN")
    private String lang;

    @Schema(description = "页码，从 1 开始")
    private Integer pageNum = 1;

    @Schema(description = "每页条数（1-200）")
    private Integer pageSize = 20;
}
