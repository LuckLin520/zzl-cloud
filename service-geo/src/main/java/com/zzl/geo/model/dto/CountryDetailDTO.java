package com.zzl.geo.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 国家详情查询入参。
 */
@Data
@Schema(description = "国家详情查询入参")
public class CountryDetailDTO {

    @Schema(description = "国家编码，支持 ISO2/ISO3", example = "CN")
    @NotBlank(message = "code 不能为空")
    private String code;

    @Schema(description = "语言代码，传入后返回 localizedName（如 zh-CN / ja / fr）", example = "zh-CN")
    private String lang;
}
