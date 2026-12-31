package com.zzl.paytest.paypal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

/**
 * PayPal 套餐响应体（GET /v1/billing/plans/{id}）。
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class PayPalPlanResp {

    private String id;

    @JsonProperty("product_id")
    private String productId;

    private String name;

    /** ACTIVE / INACTIVE / CREATED */
    private String status;

    @JsonProperty("billing_cycles")
    private List<BillingCycle> billingCycles;

    /** 取第一个计费周期，套餐至少包含一个周期 */
    public BillingCycle firstCycle() {
        return billingCycles == null || billingCycles.isEmpty() ? null : billingCycles.get(0);
    }

    /** 取周期单价，形如 19.99 */
    public String priceValue() {
        BillingCycle cycle = firstCycle();
        if (cycle == null || cycle.getPricingScheme() == null || cycle.getPricingScheme().getFixedPrice() == null) {
            return null;
        }
        return cycle.getPricingScheme().getFixedPrice().getValue();
    }

    /** 取计价币种 */
    public String currencyCode() {
        BillingCycle cycle = firstCycle();
        if (cycle == null || cycle.getPricingScheme() == null || cycle.getPricingScheme().getFixedPrice() == null) {
            return null;
        }
        return cycle.getPricingScheme().getFixedPrice().getCurrencyCode();
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class BillingCycle {
        @JsonProperty("pricing_scheme")
        private PricingScheme pricingScheme;
        private Frequency frequency;
        @JsonProperty("tenure_type")
        private String tenureType;
        private Integer sequence;
        @JsonProperty("total_cycles")
        private Integer totalCycles;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class PricingScheme {
        @JsonProperty("fixed_price")
        private FixedPrice fixedPrice;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class FixedPrice {
        @JsonProperty("currency_code")
        private String currencyCode;
        private String value;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Frequency {
        @JsonProperty("interval_unit")
        private String intervalUnit;
        @JsonProperty("interval_count")
        private Integer intervalCount;
    }
}
