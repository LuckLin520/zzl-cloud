package com.zzl.geo.platform.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "修改密码入参")
public class ChangePasswordDTO {

    @Schema(description = "原密码")
    @NotBlank(message = "原密码不能为空")
    private String oldPassword;

    @Schema(description = "新密码（6-64 位）")
    @NotBlank(message = "新密码不能为空")
    @Size(min = 6, max = 64, message = "密码长度须为 6-64 位")
    private String newPassword;
}
