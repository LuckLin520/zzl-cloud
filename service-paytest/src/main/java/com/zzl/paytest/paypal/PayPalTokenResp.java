package com.zzl.paytest.paypal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * /v1/oauth2/token 的响应体。
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class PayPalTokenResp {

    @JsonProperty("access_token")
    private String accessToken;

    @JsonProperty("token_type")
    private String tokenType;

    /** 有效期（秒），沙箱一般 32400 */
    @JsonProperty("expires_in")
    private Long expiresIn;

    private String scope;

    @JsonProperty("app_id")
    private String appId;
}
