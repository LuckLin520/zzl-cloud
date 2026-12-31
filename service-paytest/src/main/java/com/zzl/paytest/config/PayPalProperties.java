package com.zzl.paytest.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

/**
 * PayPal 对接配置。凭证通过 clientId + clientSecret 换取 access token 并自动续期。
 */
@Data
@ConfigurationProperties(prefix = "paypal")
public class PayPalProperties {

    /** 运行环境：sandbox | production */
    private String environment = "sandbox";

    /** 应用 Client ID（developer.paypal.com → Apps &amp; Credentials → Sandbox 应用） */
    private String clientId;

    /** 应用 Client Secret */
    private String clientSecret;

    /** 收银台展示的商户名 */
    private String brandName = "PayTest 测试商城";

    /** 允许的币种白名单（逗号分隔），用于挡住测试时误传的非法币种 */
    private String allowedCurrencies = "USD";

    /** 单笔订单金额上限，测试保护，防止误下大额单 */
    private BigDecimal maxAmount = new BigDecimal("9999.99");

    /** 订阅业务所属的 Product ID（在 PayPal 侧创建） */
    private String subscriptionProductId;

    /** 月度订阅套餐 ID（P- 开头） */
    private String subscriptionPlanId;

    /** 按天计费的测试套餐 ID，用于验证第二期自动扣款 */
    private String subscriptionTestPlanId;

    /** PayPal REST API 基地址，随环境切换 */
    public String getApiBase() {
        return "production".equalsIgnoreCase(environment)
                ? "https://api-m.paypal.com"
                : "https://api-m.sandbox.paypal.com";
    }
}
