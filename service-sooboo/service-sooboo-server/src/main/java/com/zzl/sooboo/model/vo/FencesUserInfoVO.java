package com.zzl.sooboo.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class FencesUserInfoVO {
    @Schema(description = "id", type = "string")
    private Long id;
    @Schema(description = "邮箱")
    private String email;
    @Schema(description = "pro到期时间")
    private LocalDateTime proExpireTime;
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
    @Schema(description = "服务器时间")
    private LocalDateTime serverTime;
}
