package com.zzl.paytest.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 前端加载 PayPal JS SDK 所需的最小配置（弹窗支付模式专用）。
 * <p>
 * 只暴露 clientId —— 它本身就是公开信息，任何接入 PayPal 的网站都会把它下发到浏览器。
 * clientSecret 永远不出服务端，只用于服务端换取 access token。
 */
@Data
public class SdkConfigVO {

    @Schema(description = "PayPal 应用 Client ID（公开信息）")
    private String clientId;

    @Schema(description = "默认币种")
    private String currency;

    @Schema(description = "运行环境：sandbox | production")
    private String environment;

    @Schema(description = "收银台展示的商户名")
    private String brandName;

    @Schema(description = "已拼好的 JS SDK 地址，前端直接挂到 <script src>")
    private String sdkUrl;
}
