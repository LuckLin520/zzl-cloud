package com.zzl.sooboo.model.dto;


import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record LoginDTO(
        @NotBlank
        @Schema(description = "邮箱")
        String email,
        @Schema(description = "密码")
        String password
) {
}
