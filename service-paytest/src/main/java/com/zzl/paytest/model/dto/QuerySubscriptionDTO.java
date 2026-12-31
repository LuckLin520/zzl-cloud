package com.zzl.paytest.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 查询订阅入参。
 */
@Data
public class QuerySubscriptionDTO {

    @Schema(description = "PayPal 订阅 ID")
    private String subscriptionId;

    @Schema(description = "本地订阅号")
    private String subscriptionNo;

    @Schema(description = "是否顺带向 PayPal 拉取最新状态，默认 false")
    private Boolean syncFromPaypal;
}
