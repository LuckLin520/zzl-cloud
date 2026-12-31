package com.zzl.geo.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 国家查询入参。
 */
@Data
@Schema(description = "国家查询入参")
public class CountryQueryDTO {

    @Schema(description = "关键字（名称/本地名/ISO2/ISO3 模糊匹配）", example = "chin")
    private String keyword;

    @Schema(description = "大洲过滤，如 Asia / Europe / Africa / Oceania / Americas / Antarctic", example = "Asia")
    private String region;

    @Schema(description = "精确 ISO2 过滤", example = "CN")
    private String iso2;

    @Schema(description = "语言代码，传入后返回 localizedName（如 zh-CN / ja / fr）", example = "zh-CN")
    private String lang;

    @Schema(description = "页码，从 1 开始")
    private Integer pageNum = 1;

    @Schema(description = "每页条数（1-200）")
    private Integer pageSize = 20;
}
