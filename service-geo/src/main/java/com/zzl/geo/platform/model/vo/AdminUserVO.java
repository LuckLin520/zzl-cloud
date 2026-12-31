package com.zzl.geo.platform.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Schema(description = "管理端用户视图")
public class AdminUserVO {

    private Long id;

    private String username;

    private String nickname;

    private String role;

    private BigDecimal balance;

    private Integer status;

    @Schema(description = "API Key 数量")
    private Long keyCount;

    private LocalDateTime createTime;
}
