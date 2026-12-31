package com.zzl.paytest.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 订阅操作入参：暂停 / 恢复 / 取消。
 */
@Data
public class SubscriptionActionDTO {

    @Schema(description = "PayPal 订阅 ID")
    @NotBlank(message = "subscriptionId 不能为空")
    @Size(max = 64, message = "subscriptionId 不能超过 64 个字符")
    private String subscriptionId;

    @Schema(description = "操作原因，PayPal 侧必填，为空时用默认文案")
    @Size(max = 128, message = "原因不能超过 128 个字符")
    private String reason;
}
