package com.zzl.geo.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 州省查询入参。
 */
@Data
@Schema(description = "州省查询入参")
public class StateQueryDTO {

    @Schema(description = "国家 ISO2 编码（必填）", example = "CN")
    @NotBlank(message = "countryCode 不能为空")
    private String countryCode;

    @Schema(description = "关键字（名称/本地名模糊匹配）", example = "广东")
    private String keyword;

    @Schema(description = "行政类型过滤，如 province / state / district")
    private String type;

    @Schema(description = "语言代码，传入后返回 localizedName（如 zh-CN / ja / fr）", example = "zh-CN")
    private String lang;

    @Schema(description = "页码，从 1 开始")
    private Integer pageNum = 1;

    @Schema(description = "每页条数（1-200）")
    private Integer pageSize = 20;
}
