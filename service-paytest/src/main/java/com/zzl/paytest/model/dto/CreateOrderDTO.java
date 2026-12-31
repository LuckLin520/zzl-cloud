package com.zzl.paytest.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 创建订单入参。
 */
@Data
public class CreateOrderDTO {

    @Schema(description = "商品明细")
    @NotEmpty(message = "至少需要一个商品")
    @Size(max = 20, message = "单笔订单商品行不能超过 20 行")
    @Valid
    private List<OrderItemDTO> items;

    @Schema(description = "币种，如 USD")
    @NotBlank(message = "币种不能为空")
    @Size(min = 3, max = 3, message = "币种为 3 位 ISO 4217 代码")
    private String currency;

    @Schema(description = "优惠金额")
    @DecimalMin(value = "0.00", message = "优惠金额不能为负")
    @Digits(integer = 8, fraction = 2, message = "优惠金额最多 8 位整数、2 位小数")
    private BigDecimal discountFee = BigDecimal.ZERO;

    @Schema(description = "备注")
    @Size(max = 255, message = "备注不能超过 255 个字符")
    private String remark;
}
