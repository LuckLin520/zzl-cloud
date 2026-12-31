package com.zzl.paytest.paypal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

/**
 * PayPal 订单接口响应体（/v2/checkout/orders 的 create / get / capture 三个接口共用同一结构）。
 * <p>
 * 只映射本项目用得到的字段，其余靠 ignoreUnknown 忽略；PayPal 字段是 snake_case，逐个用 @JsonProperty 对齐。
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class PayPalOrderResp {

    /** PayPal 订单 ID */
    private String id;

    /** CREATED / APPROVED / COMPLETED / VOIDED */
    private String status;

    @JsonProperty("purchase_units")
    private List<PurchaseUnit> purchaseUnits;

    private Payer payer;

    @JsonProperty("payment_source")
    private PaymentSource paymentSource;

    /** 出错时 PayPal 返回的错误名，如 UNPROCESSABLE_ENTITY */
    private String name;

    /** 出错时的可读信息 */
    private String message;

    /** 出错明细，细节在 details[].issue 里，如 ORDER_ALREADY_CAPTURED */
    private List<Detail> details;

    /**
     * 取第一笔捕获结果；未捕获时返回 null。
     */
    public Capture firstCapture() {
        if (purchaseUnits == null) {
            return null;
        }
        return purchaseUnits.stream()
                .filter(unit -> unit.getPayments() != null && unit.getPayments().getCaptures() != null)
                .flatMap(unit -> unit.getPayments().getCaptures().stream())
                .findFirst()
                .orElse(null);
    }

    /**
     * 取卖家侧实收金额明细（含 PayPal 手续费）。
     */
    public Breakdown firstBreakdown() {
        Capture capture = firstCapture();
        return capture == null ? null : capture.getSellerReceivableBreakdown();
    }

    /**
     * 取错误明细里的第一个 issue 码，用于识别 ORDER_ALREADY_CAPTURED 这类可幂等复用的场景。
     */
    public String firstIssue() {
        if (details == null || details.isEmpty()) {
            return null;
        }
        return details.get(0).getIssue();
    }

    /**
     * 拼接一行可读的错误描述，便于直接抛业务异常。
     */
    public String errorText() {
        StringBuilder sb = new StringBuilder();
        if (name != null) {
            sb.append(name);
        }
        if (firstIssue() != null) {
            sb.append(sb.isEmpty() ? "" : " ").append("[").append(firstIssue()).append("]");
        }
        if (message != null) {
            sb.append(sb.isEmpty() ? "" : " ").append(message);
        }
        return sb.isEmpty() ? "PayPal 返回未知错误" : sb.toString();
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class PurchaseUnit {
        @JsonProperty("reference_id")
        private String referenceId;
        private Amount amount;
        private Payments payments;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Payments {
        private List<Capture> captures;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Capture {
        private String id;
        private String status;
        private Amount amount;
        @JsonProperty("final_capture")
        private Boolean finalCapture;
        @JsonProperty("seller_receivable_breakdown")
        private Breakdown sellerReceivableBreakdown;
        @JsonProperty("create_time")
        private String createTime;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Amount {
        @JsonProperty("currency_code")
        private String currencyCode;
        private String value;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Breakdown {
        @JsonProperty("gross_amount")
        private Amount grossAmount;
        @JsonProperty("paypal_fee")
        private Amount paypalFee;
        @JsonProperty("net_amount")
        private Amount netAmount;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Payer {
        private PayerName name;
        @JsonProperty("email_address")
        private String emailAddress;
        @JsonProperty("payer_id")
        private String payerId;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class PayerName {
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
    public static class PaymentSource {
        private PaymentSourcePayPal paypal;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class PaymentSourcePayPal {
        @JsonProperty("email_address")
        private String emailAddress;
        @JsonProperty("account_id")
        private String accountId;
        private PayerName name;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Detail {
        private String issue;
        private String description;
    }
}
