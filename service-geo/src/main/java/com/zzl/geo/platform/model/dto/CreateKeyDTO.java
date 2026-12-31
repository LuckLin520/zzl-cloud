package com.zzl.geo.platform.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "创建 API Key 入参")
public class CreateKeyDTO {

    @Schema(description = "密钥名称（便于识别用途）", example = "生产环境")
    @NotBlank(message = "密钥名称不能为空")
    @Size(max = 64, message = "名称最长 64 位")
    private String name;
}
