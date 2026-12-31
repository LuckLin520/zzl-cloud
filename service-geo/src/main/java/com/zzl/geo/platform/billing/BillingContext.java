package com.zzl.geo.platform.billing;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 单次开放 API 调用的计费上下文：ApiKeyInterceptor 填充，BillingAdvice 消费，请求级 ThreadLocal。
 */
public final class BillingContext {

    private static final ThreadLocal<CallCtx> HOLDER = new ThreadLocal<>();

    private BillingContext() {
    }

    public static void set(CallCtx ctx) {
        HOLDER.set(ctx);
    }

    public static CallCtx get() {
        return HOLDER.get();
    }

    public static void clear() {
        HOLDER.remove();
    }

    @Data
    public static class CallCtx {

        private Long userId;
        private Long keyId;
        /** 命中的计费商品编码（未定价接口为 null） */
        private String productCode;
        private String method;
        private String path;
        private String clientIp;
        /** 本次单价（元/次），0 或 null = 免费 */
        private BigDecimal price;
        private long startNanos;
        /** 已完成扣费/记录，afterCompletion 兜底不再重复写 */
        private volatile boolean logged;
    }
}
