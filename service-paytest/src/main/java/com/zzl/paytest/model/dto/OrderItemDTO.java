package com.zzl.paytest.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 订单商品行。
 */
@Data
public class OrderItemDTO {

    @Schema(description = "商品名称")
    @NotBlank(message = "商品名称不能为空")
    @Size(max = 127, message = "商品名称不能超过 127 个字符")
    private String name;

    @Schema(description = "商品描述")
    @Size(max = 127, message = "商品描述不能超过 127 个字符")
    private String description;

    @Schema(description = "数量")
    @NotNull(message = "商品数量不能为空")
    @Min(value = 1, message = "商品数量至少为 1")
    @Max(value = 999, message = "商品数量不能超过 999")
    private Integer quantity = 1;

    @Schema(description = "单价")
    @NotNull(message = "商品单价不能为空")
    @DecimalMin(value = "0.01", message = "商品单价必须大于 0")
    @Digits(integer = 8, fraction = 2, message = "商品单价最多 8 位整数、2 位小数")
    private BigDecimal unitAmount;

    /**
     * 行小计（只读，序列化时输出，反序列化忽略）。
     */
    public BigDecimal getAmount() {
        if (unitAmount == null || quantity == null) {
            return null;
        }
        return unitAmount.multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP);
    }
}
