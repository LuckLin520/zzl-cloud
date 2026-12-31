package com.zzl.paytest.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 同步订阅入参。
 */
@Data
public class SyncSubscriptionDTO {

    @Schema(description = "PayPal 订阅 ID，即弹窗批准回调里的 subscriptionID")
    @NotBlank(message = "subscriptionId 不能为空")
    @Size(max = 64, message = "subscriptionId 不能超过 64 个字符")
    private String subscriptionId;

    @Schema(description = "本地套餐标识：MONTHLY / DAILY_TEST，用于区分测试套餐")
    @Size(max = 24, message = "planCode 不能超过 24 个字符")
    private String planCode;

    @Schema(description = "备注")
    @Size(max = 255, message = "备注不能超过 255 个字符")
    private String remark;
}
