package com.zzl.geo.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 行政区划树查询入参（懒加载树：一次一层，避免全球 15 万城市全量展开）。
 */
@Data
@Schema(description = "行政区划树查询入参")
public class DivisionTreeDTO {

    @Schema(description = "国家 ISO2 编码（必填）", example = "CN")
    @NotBlank(message = "countryCode 不能为空")
    private String countryCode;

    @Schema(description = "是否携带每个州省下的城市（数据量大时建议分页查询 /cities 代替）")
    private Boolean withCities = false;

    @Schema(description = "语言代码，传入后返回 localizedName（如 zh-CN / ja / fr）", example = "zh-CN")
    private String lang;
}
