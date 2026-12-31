package com.zzl.geo.platform.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Schema(description = "平台用户信息")
public class UserVO {

    @Schema(description = "用户 ID")
    private Long id;

    private String username;

    private String nickname;

    @Schema(description = "USER / ADMIN")
    private String role;

    @Schema(description = "余额（元）")
    private BigDecimal balance;

    private Integer status;

    private LocalDateTime createTime;
}
