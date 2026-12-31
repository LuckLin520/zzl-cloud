package com.zzl.paytest.paypal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

/**
 * PayPal 订阅交易列表响应体（GET /v1/billing/subscriptions/{id}/transactions）。
 * <p>
 * 只包含已完成的扣款；订阅未激活时该接口返回 404，由上层按「无流水」处理。
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class PayPalSubscriptionTxnResp {

    private List<Txn> transactions;

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Txn {

        /** 交易 ID */
        private String id;

        @JsonProperty("amount_with_breakdown")
        private AmountBreakdown amountWithBreakdown;

        @JsonProperty("payer_name")
        private PayPalSubscriptionResp.PersonName payerName;

        @JsonProperty("payer_email")
        private String payerEmail;

        private String time;

        /** 交易状态，扣款成功为 COMPLETED */
        private String status;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class AmountBreakdown {
        @JsonProperty("gross_amount")
        private Amount grossAmount;
        @JsonProperty("fee_amount")
        private Amount feeAmount;
        @JsonProperty("net_amount")
        private Amount netAmount;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Amount {
        @JsonProperty("currency_code")
        private String currencyCode;
        private String value;
    }
}
