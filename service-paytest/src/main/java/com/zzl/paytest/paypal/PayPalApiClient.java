package com.zzl.paytest.paypal;

import com.zzl.commonbase.exception.BusinessException;
import com.zzl.commonbase.utils.R;
import com.zzl.paytest.config.PayPalProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.function.Supplier;

/**
 * PayPal REST API 客户端：负责 access token 的获取与缓存，以及订单三件套（创建 / 查询 / 捕获）。
 * <p>
 * token 策略：用 clientId + clientSecret 走 client_credentials 换取并缓存，剩余有效期不足 60 秒时自动续期。
 * 不支持配置静态 token —— 沙箱 token 仅 3~8 小时有效，手工维护没有意义。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PayPalApiClient {

    private final RestClient payPalRestClient;

    private final PayPalProperties properties;

    private final ObjectMapper objectMapper;

    /** 缓存的 access token */
    private volatile String cachedToken;

    /** token 过期时间（epoch 秒） */
    private volatile long tokenExpireAt;

    /**
     * 创建订单。PayPal 侧状态为 CREATED。
     */
    public PayPalOrderResp createOrder(Map<String, Object> payload) {
        return call("创建订单", () -> payPalRestClient.post()
                .uri("/v2/checkout/orders")
                .headers(this::authHeaders)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .onStatus(HttpStatusCode::isError, (request, response) -> {
                    throw buildApiException(response);
                })
                .body(PayPalOrderResp.class));
    }

    /**
     * 查询订单，用于核对状态、或捕获失败时兜底读取真实结果。
     */
    public PayPalOrderResp getOrder(String paypalOrderId) {
        return call("查询订单", () -> payPalRestClient.get()
                .uri("/v2/checkout/orders/{id}", paypalOrderId)
                .headers(this::authHeaders)
                .retrieve()
                .onStatus(HttpStatusCode::isError, (request, response) -> {
                    throw buildApiException(response);
                })
                .body(PayPalOrderResp.class));
    }

    /**
     * 捕获付款：把买家已批准的授权真正扣款，成功后订单状态变 COMPLETED。
     * <p>
     * 重复调用会返回 UNPROCESSABLE_ENTITY / ORDER_ALREADY_CAPTURED，由上层做幂等处理。
     */
    public PayPalOrderResp captureOrder(String paypalOrderId) {
        return call("捕获付款", () -> payPalRestClient.post()
                .uri("/v2/checkout/orders/{id}/capture", paypalOrderId)
                .headers(this::authHeaders)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of())
                .retrieve()
                .onStatus(HttpStatusCode::isError, (request, response) -> {
                    throw buildApiException(response);
                })
                .body(PayPalOrderResp.class));
    }

    /**
     * 查询订阅，用于拉取状态、下次扣款时间与最近一期扣款金额。
     */
    public PayPalSubscriptionResp getSubscription(String subscriptionId) {
        return call("查询订阅", () -> payPalRestClient.get()
                .uri("/v1/billing/subscriptions/{id}", subscriptionId)
                .headers(this::authHeaders)
                .retrieve()
                .onStatus(HttpStatusCode::isError, (request, response) -> {
                    throw buildApiException(response);
                })
                .body(PayPalSubscriptionResp.class));
    }

    /**
     * 查询套餐，用于订阅页展示价格与计费周期。
     */
    public PayPalPlanResp getPlan(String planId) {
        return call("查询套餐", () -> payPalRestClient.get()
                .uri("/v1/billing/plans/{id}", planId)
                .headers(this::authHeaders)
                .retrieve()
                .onStatus(HttpStatusCode::isError, (request, response) -> {
                    throw buildApiException(response);
                })
                .body(PayPalPlanResp.class));
    }

    /**
     * 查询订阅已完成的扣款流水。
     * <p>
     * start_time / end_time 必须是带秒的 UTC（形如 2026-09-24T00:00:00Z），带时区偏移会被拒；
     * 订阅未激活时该接口返回 404，由上层按「无流水」处理。
     */
    public PayPalSubscriptionTxnResp listSubscriptionTransactions(String subscriptionId,
                                                                  String startTime, String endTime) {
        return call("查询订阅流水", () -> payPalRestClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/v1/billing/subscriptions/{id}/transactions")
                        .queryParam("start_time", startTime)
                        .queryParam("end_time", endTime)
                        .build(subscriptionId))
                .headers(this::authHeaders)
                .retrieve()
                .onStatus(HttpStatusCode::isError, (request, response) -> {
                    throw buildApiException(response);
                })
                .body(PayPalSubscriptionTxnResp.class));
    }

    /**
     * 取消订阅。终态，取消后无法恢复，只能重新订阅。
     */
    public void cancelSubscription(String subscriptionId, String reason) {
        callVoid("取消订阅", () -> payPalRestClient.post()
                .uri("/v1/billing/subscriptions/{id}/cancel", subscriptionId)
                .headers(this::authHeaders)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("reason", reason))
                .retrieve()
                .onStatus(HttpStatusCode::isError, (request, response) -> {
                    throw buildApiException(response);
                })
                .toBodilessEntity());
    }

    /**
     * 暂停订阅，暂停期间不再扣款，可用 {@link #activateSubscription} 恢复。
     */
    public void suspendSubscription(String subscriptionId, String reason) {
        callVoid("暂停订阅", () -> payPalRestClient.post()
                .uri("/v1/billing/subscriptions/{id}/suspend", subscriptionId)
                .headers(this::authHeaders)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("reason", reason))
                .retrieve()
                .onStatus(HttpStatusCode::isError, (request, response) -> {
                    throw buildApiException(response);
                })
                .toBodilessEntity());
    }

    /**
     * 恢复被暂停的订阅，恢复后继续按周期扣款。
     */
    public void activateSubscription(String subscriptionId, String reason) {
        callVoid("恢复订阅", () -> payPalRestClient.post()
                .uri("/v1/billing/subscriptions/{id}/activate", subscriptionId)
                .headers(this::authHeaders)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("reason", reason))
                .retrieve()
                .onStatus(HttpStatusCode::isError, (request, response) -> {
                    throw buildApiException(response);
                })
                .toBodilessEntity());
    }

    /**
     * 取当前可用的 access token，带缓存与提前续期。
     */
    public String getAccessToken() {
        long now = Instant.now().getEpochSecond();
        String token = cachedToken;
        if (token != null && now < tokenExpireAt - 60) {
            return token;
        }
        synchronized (this) {
            now = Instant.now().getEpochSecond();
            if (cachedToken != null && now < tokenExpireAt - 60) {
                return cachedToken;
            }
            return refreshAccessToken(now);
        }
    }

    private String refreshAccessToken(long now) {
        if (!StringUtils.hasText(properties.getClientId()) || !StringUtils.hasText(properties.getClientSecret())) {
            throw new BusinessException(R.error(
                    "PayPal 未配置凭证：请设置 paypal.client-id 与 paypal.client-secret（或对应环境变量 "
                            + "PAYPAL_CLIENT_ID / PAYPAL_CLIENT_SECRET）"));
        }
        PayPalTokenResp resp = fetchTokenByClientCredentials();
        cachedToken = resp.getAccessToken();
        long expiresIn = resp.getExpiresIn() == null ? 3000L : resp.getExpiresIn();
        tokenExpireAt = now + expiresIn;
        log.info("[PayPal] access token 已刷新，有效期 {} 秒，环境 {}", expiresIn, properties.getEnvironment());
        return cachedToken;
    }

    private PayPalTokenResp fetchTokenByClientCredentials() {
        String basic = Base64.getEncoder().encodeToString(
                (properties.getClientId() + ":" + properties.getClientSecret()).getBytes(StandardCharsets.UTF_8));
        try {
            PayPalTokenResp resp = payPalRestClient.post()
                    .uri("/v1/oauth2/token")
                    .header(HttpHeaders.AUTHORIZATION, "Basic " + basic)
                    .header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body("grant_type=client_credentials")
                    .retrieve()
                    .body(PayPalTokenResp.class);
            if (resp == null || !StringUtils.hasText(resp.getAccessToken())) {
                throw new BusinessException(R.error("PayPal 未返回 access_token，请检查 client-id / client-secret"));
            }
            return resp;
        } catch (RestClientResponseException e) {
            log.error("[PayPal] 换取 access_token 失败 HTTP {} body={}", e.getStatusCode().value(),
                    e.getResponseBodyAsString());
            throw new BusinessException(R.error("PayPal 换取 access_token 失败（HTTP " + e.getStatusCode().value()
                    + "）：请检查 client-id / client-secret 是否属于 " + properties.getEnvironment() + " 环境"));
        } catch (RestClientException e) {
            log.error("[PayPal] 换取 access_token 请求异常", e);
            throw new BusinessException(R.error("PayPal 换取 access_token 请求异常：" + e.getMessage()));
        }
    }

    private void authHeaders(HttpHeaders headers) {
        headers.setBearerAuth(getAccessToken());
    }

    /**
     * 把 PayPal 的错误响应（已经是 error 状态）读成异常。
     * <p>
     * 这里不能用 ClientHttpResponse#bodyTo —— 当前 Spring 版本的 ClientHttpResponse 没有该方法，
     * 直接读流后自行反序列化，顺便保留原始报文用于排查。
     */
    private PayPalApiException buildApiException(ClientHttpResponse response) throws IOException {
        int status = response.getStatusCode().value();
        String raw = null;
        try {
            raw = StreamUtils.copyToString(response.getBody(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.warn("[PayPal] 读取错误响应流失败 HTTP {}：{}", status, e.getMessage());
        }
        PayPalOrderResp errorBody = null;
        if (StringUtils.hasText(raw)) {
            try {
                errorBody = objectMapper.readValue(raw, PayPalOrderResp.class);
            } catch (Exception e) {
                log.warn("[PayPal] 错误响应不是预期的 JSON 结构 HTTP {}：{}", status, e.getMessage());
            }
        }
        PayPalApiException exception = new PayPalApiException(status, errorBody, raw);
        log.error("[PayPal] 接口调用失败 HTTP {}：{}", status, exception.getMessage());
        return exception;
    }

    /**
     * 无响应体的调用（PayPal 的取消 / 暂停 / 恢复订阅均返回 204），不能走 {@link #call}，
     * 后者会把 null 响应体当成「返回空响应」报错。
     */
    private void callVoid(String action, Runnable runnable) {
        try {
            runnable.run();
        } catch (PayPalApiException | BusinessException e) {
            throw e;
        } catch (RestClientException e) {
            log.error("[PayPal] {} 请求异常", action, e);
            throw new BusinessException(R.error("PayPal " + action + "请求异常：" + e.getMessage()));
        }
    }

    private <T> T call(String action, Supplier<T> supplier) {
        try {
            T resp = supplier.get();
            if (resp == null) {
                throw new BusinessException(R.error("PayPal " + action + "返回空响应"));
            }
            return resp;
        } catch (PayPalApiException | BusinessException e) {
            throw e;
        } catch (RestClientException e) {
            log.error("[PayPal] {} 请求异常", action, e);
            throw new BusinessException(R.error("PayPal " + action + "请求异常：" + e.getMessage()));
        }
    }
}
