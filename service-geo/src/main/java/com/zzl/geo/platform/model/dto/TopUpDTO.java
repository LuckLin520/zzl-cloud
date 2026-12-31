package com.zzl.geo.platform.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "管理员充值/调减余额入参")
public class TopUpDTO {

    @Schema(description = "变动金额（元，正数充值、负数调减）", example = "100")
    @NotNull(message = "金额不能为空")
    private BigDecimal amount;

    @Schema(description = "备注（如收款凭证/客服工单号）")
    @NotBlank(message = "备注不能为空")
    private String remark;
}
