package com.zzl.paytest.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 订阅页前端配置：JS SDK 地址 + 可选套餐列表。
 */
@Data
public class SubSdkConfigVO {

    @Schema(description = "PayPal Client ID（公开信息，Secret 不出服务端）")
    private String clientId;

    @Schema(description = "计价币种")
    private String currency;

    @Schema(description = "运行环境：sandbox | production")
    private String environment;

    @Schema(description = "收银台展示的商户名")
    private String brandName;

    @Schema(description = "PayPal 订阅版 JS SDK 地址")
    private String sdkUrl;

    @Schema(description = "可选套餐")
    private List<SubPlanVO> plans;
}
