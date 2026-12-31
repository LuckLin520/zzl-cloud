package com.zzl.paytest.paypal;

import lombok.Getter;
import org.springframework.util.StringUtils;

/**
 * PayPal 接口调用失败异常。
 * <p>
 * 保留 HTTP 状态码、解析后的错误体与原始报文，便于上层识别 ORDER_ALREADY_CAPTURED 这类「可幂等复用」的错误。
 */
@Getter
public class PayPalApiException extends RuntimeException {

    private static final int MAX_MESSAGE_LENGTH = 800;

    private final int httpStatus;

    /** 解析成功时的 PayPal 错误体，解析失败为 null */
    private final PayPalOrderResp errorBody;

    /** PayPal 返回的原始报文，解析失败时靠它兜底排查 */
    private final String rawBody;

    public PayPalApiException(int httpStatus, PayPalOrderResp errorBody, String rawBody) {
        super(buildMessage(httpStatus, errorBody, rawBody));
        this.httpStatus = httpStatus;
        this.errorBody = errorBody;
        this.rawBody = rawBody;
    }

    /**
     * 订单已被捕获过（重复调用捕获接口的典型场景），调用方据此做幂等返回而不是报错。
     */
    public boolean isOrderAlreadyCaptured() {
        return errorBody != null && "ORDER_ALREADY_CAPTURED".equals(errorBody.firstIssue());
    }

    private static String buildMessage(int httpStatus, PayPalOrderResp errorBody, String rawBody) {
        StringBuilder sb = new StringBuilder();
        if (errorBody != null) {
            sb.append(errorBody.errorText());
        } else {
            sb.append("PayPal 接口返回 HTTP ").append(httpStatus);
            if (StringUtils.hasText(rawBody)) {
                sb.append("：").append(rawBody);
            }
        }
        String message = sb.toString();
        return message.length() > MAX_MESSAGE_LENGTH ? message.substring(0, MAX_MESSAGE_LENGTH) : message;
    }
}
