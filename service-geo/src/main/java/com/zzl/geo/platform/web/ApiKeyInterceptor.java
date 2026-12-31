package com.zzl.geo.platform.web;

import cn.hutool.crypto.SecureUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.zzl.commonbase.enums.CodeEnum;
import com.zzl.commonbase.exception.BusinessException;
import com.zzl.geo.common.ClientIp;
import com.zzl.geo.mapper.ApiKeyMapper;
import com.zzl.geo.mapper.ApiUserMapper;
import com.zzl.geo.model.entity.ApiKeyDO;
import com.zzl.geo.model.entity.ApiProductDO;
import com.zzl.geo.model.entity.ApiUserDO;
import com.zzl.geo.platform.billing.BillingContext;
import com.zzl.geo.platform.billing.BillingContext.CallCtx;
import com.zzl.geo.platform.service.ApiKeyService;
import com.zzl.geo.platform.service.BillingService;
import com.zzl.geo.platform.service.ProductService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * 开放 API 计费鉴权：X-API-Key（或 apiKey 参数）→ Key 哈希查库 → 账号/密钥状态 →
 * 按方法+路径匹配计费商品并预检余额；成功后的扣费与日志由 BillingAdvice 完成。
 * <p>
 * 每次调用实时查库，禁用/删除 Key 立即生效；未定价接口放行但不计费。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ApiKeyInterceptor implements HandlerInterceptor {

    private final ApiKeyMapper keyMapper;
    private final ApiUserMapper userMapper;
    private final ProductService productService;
    private final BillingService billingService;

    @Override
    public boolean preHandle(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        BillingContext.clear();
        String key = request.getHeader("X-API-Key");
        if (!StringUtils.hasText(key)) {
            key = request.getParameter("apiKey");
        }
        if (!StringUtils.hasText(key)) {
            throw new BusinessException(CodeEnum.OPEN_API_KEY_MISSING);
        }

        ApiKeyDO keyDO = keyMapper.selectOne(Wrappers.<ApiKeyDO>lambdaQuery()
                .eq(ApiKeyDO::getKeyHash, SecureUtil.sha256(key.trim())));
        if (keyDO == null) {
            throw new BusinessException(CodeEnum.OPEN_API_KEY_INVALID);
        }
        if (keyDO.getStatus() == null || keyDO.getStatus() != 1) {
            throw new BusinessException(CodeEnum.OPEN_API_KEY_DISABLED);
        }
        if (keyDO.getExpireAt() != null && keyDO.getExpireAt().isBefore(LocalDateTime.now())) {
            throw new BusinessException(CodeEnum.OPEN_API_KEY_EXPIRED);
        }
        ApiUserDO user = userMapper.selectById(keyDO.getUserId());
        if (user == null) {
            throw new BusinessException(CodeEnum.OPEN_API_KEY_INVALID);
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(CodeEnum.OPEN_ACCOUNT_DISABLED);
        }

        ApiProductDO product = productService.match(request.getMethod(), request.getRequestURI());
        boolean chargeable = product != null && product.getEnabled() != null && product.getEnabled() == 1
                && product.getPrice() != null && product.getPrice().signum() > 0;
        if (chargeable) {
            billingService.precheck(user.getId(), product.getPrice());
        }

        CallCtx ctx = new CallCtx();
        ctx.setUserId(user.getId());
        ctx.setKeyId(keyDO.getId());
        ctx.setProductCode(chargeable ? product.getCode() : (product != null ? product.getCode() : null));
        ctx.setMethod(request.getMethod());
        ctx.setPath(request.getRequestURI());
        ctx.setClientIp(ClientIp.resolve(request));
        ctx.setPrice(chargeable ? product.getPrice() : java.math.BigDecimal.ZERO);
        ctx.setStartNanos(System.nanoTime());
        BillingContext.set(ctx);

        // 最近使用时间节流刷新（1 小时一次），避免每次调用都写库
        LocalDateTime lastUsed = keyDO.getLastUsedAt();
        if (lastUsed == null || lastUsed.until(LocalDateTime.now(), ChronoUnit.MINUTES) >= 60) {
            keyMapper.touchLastUsed(keyDO.getId());
        }
        return true;
    }

    /** 兜底：未走到响应体（如直接抛异常无 advice 场景）时补记失败日志 */
    @Override
    public void afterCompletion(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
                                @NonNull Object handler, Exception ex) {
        CallCtx ctx = BillingContext.get();
        if (ctx != null && !ctx.isLogged()) {
            try {
                billingService.logCall(ctx, false);
            } catch (Exception e) {
                log.error("[platform] 调用日志兜底记录失败", e);
            } finally {
                BillingContext.clear();
            }
        }
    }
}
