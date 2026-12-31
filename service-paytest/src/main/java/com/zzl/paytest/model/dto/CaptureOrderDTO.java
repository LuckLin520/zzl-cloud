package com.zzl.paytest.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 捕获付款入参。
 * <p>
 * 页面在 PayPal 弹窗内批准后拿到 orderID / payerID 回传，服务端据此调 PayPal 的 capture 接口真正扣款。
 */
@Data
public class CaptureOrderDTO {

    @Schema(description = "PayPal 订单 ID，即弹窗批准回调里的 orderID")
    @NotBlank(message = "paypalOrderId 不能为空")
    private String paypalOrderId;

    @Schema(description = "PayPal 付款人 ID，即弹窗批准回调里的 payerID")
    private String payerId;
}
