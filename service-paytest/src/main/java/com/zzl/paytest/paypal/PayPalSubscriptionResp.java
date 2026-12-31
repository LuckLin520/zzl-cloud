package com.zzl.paytest.paypal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * PayPal 订阅接口响应体（GET /v1/billing/subscriptions/{id}）。
 * <p>
 * billing_info 只在订阅激活后才出现；未授权（APPROVAL_PENDING）时该节点整体缺失。
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class PayPalSubscriptionResp {

    /** 订阅 ID，I- 开头 */
    private String id;

    /** APPROVAL_PENDING / APPROVED / ACTIVE / SUSPENDED / CANCELLED / EXPIRED */
    private String status;

    @JsonProperty("plan_id")
    private String planId;

    @JsonProperty("start_time")
    private String startTime;

    @JsonProperty("create_time")
    private String createTime;

    @JsonProperty("status_update_time")
    private String statusUpdateTime;

    private Subscriber subscriber;

    @JsonProperty("billing_info")
    private BillingInfo billingInfo;

    /** 买家姓名，未激活或买家未公开姓名时返回 null */
    public String subscriberFullName() {
        if (subscriber == null || subscriber.getName() == null) {
            return null;
        }
        return subscriber.getName().fullName();
    }

    public String subscriberEmail() {
        return subscriber == null ? null : subscriber.getEmailAddress();
    }

    /** 取最近一期扣款金额，未扣过款时返回 null */
    public Amount lastPaymentAmount() {
        return billingInfo == null || billingInfo.getLastPayment() == null
                ? null : billingInfo.getLastPayment().getAmount();
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Subscriber {
        private PersonName name;
        @JsonProperty("email_address")
        private String emailAddress;
        @JsonProperty("payer_id")
        private String payerId;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class PersonName {
        @JsonProperty("given_name")
        private String givenName;
        private String surname;

        public String fullName() {
            String given = givenName == null ? "" : givenName;
            String sur = surname == null ? "" : surname;
            return (given + " " + sur).trim();
        }
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class BillingInfo {
        @JsonProperty("outstanding_balance")
        private Amount outstandingBalance;
        @JsonProperty("next_billing_time")
        private String nextBillingTime;
        @JsonProperty("final_payment_time")
        private String finalPaymentTime;
        @JsonProperty("failed_payments_count")
        private Integer failedPaymentsCount;
        @JsonProperty("last_payment")
        private LastPayment lastPayment;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class LastPayment {
        private String time;
        private Amount amount;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Amount {
        @JsonProperty("currency_code")
        private String currencyCode;
        private String value;
    }
}
