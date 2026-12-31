package com.zzl.geo.platform.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 通用启停状态入参（1 启用 0 禁用） */
@Data
@Schema(description = "启停状态入参")
public class StatusDTO {

    @Schema(description = "状态：1 启用 / 0 禁用")
    @NotNull(message = "状态不能为空")
    @Min(0)
    @Max(1)
    private Integer status;
}
