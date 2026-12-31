package com.zzl.geo.platform.web;

import com.zzl.commonbase.utils.R;
import com.zzl.geo.platform.billing.BillingContext;
import com.zzl.geo.platform.billing.BillingContext.CallCtx;
import com.zzl.geo.platform.service.BillingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

/**
 * 计费出口：开放 API 响应成功（R.success=true）才扣费，失败只记日志；
 * 未携带计费上下文（门户接口/异常早期返回）的响应不受影响。
 */
@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class BillingAdvice implements ResponseBodyAdvice<Object> {

    private final BillingService billingService;

    @Override
    public boolean supports(MethodParameter returnType, Class converterType) {
        return BillingContext.get() != null;
    }

    @Override
    public Object beforeBodyWrite(Object body, MethodParameter returnType, MediaType selectedContentType,
                                  Class selectedConverterType, ServerHttpRequest request,
                                  ServerHttpResponse response) {
        CallCtx ctx = BillingContext.get();
        if (ctx == null) {
            return body;
        }
        try {
            boolean success = body instanceof R r && Boolean.TRUE.equals(r.getSuccess());
            if (success) {
                billingService.consume(ctx);
            } else {
                billingService.logCall(ctx, false);
            }
        } catch (Exception e) {
            // 计费故障绝不影响响应返回，日志补记失败仅打点告警
            log.error("[platform] 计费处理失败：{} {}", ctx.getMethod(), ctx.getPath(), e);
        } finally {
            BillingContext.clear();
        }
        return body;
    }
}
