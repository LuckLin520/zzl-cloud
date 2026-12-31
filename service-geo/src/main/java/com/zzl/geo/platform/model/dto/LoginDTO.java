package com.zzl.geo.platform.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "开放平台登录入参（邮箱或用户名）")
public class LoginDTO {

    @Schema(description = "登录账号（邮箱或用户名）", example = "dev@example.com")
    @NotBlank(message = "登录账号不能为空")
    @Size(max = 128, message = "登录账号最长 128 位")
    private String account;

    @Schema(description = "密码")
    @NotBlank(message = "密码不能为空")
    private String password;
}
