package com.zzl.sooboo.model.dto;


import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegistDTO(
        @NotBlank
        @Schema(description = "邮箱")
        String email,
        @NotBlank
        @Size(min = 6, max = 16)
        @Schema(description = "密码")
        String password,
        @NotBlank
        @Schema(description = "邮箱验证码")
        String emailCode
) {
}
