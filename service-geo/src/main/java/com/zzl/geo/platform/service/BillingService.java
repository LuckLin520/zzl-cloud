package com.zzl.geo.platform.service;

import com.zzl.commonbase.enums.CodeEnum;
import com.zzl.commonbase.exception.BusinessException;
import com.zzl.geo.mapper.ApiCallLogMapper;
import com.zzl.geo.mapper.ApiUserMapper;
import com.zzl.geo.model.entity.ApiCallLogDO;
import com.zzl.geo.platform.billing.BillingContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 按次计费：调用前余额预检（拦截器），响应成功后扣费（ResponseBodyAdvice），
 * 失败/免费调用只记日志不扣费。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BillingService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private final ApiUserMapper userMapper;
    private final ApiCallLogMapper callLogMapper;
    private final AuthService authService;

    /** 调用前余额预检：不足直接拒绝，避免"先服务后扣费"被白嫖 */
    public void precheck(Long userId, BigDecimal price) {
        if (price == null || price.signum() <= 0) {
            return;
        }
        BigDecimal balance = userMapper.selectBalance(userId);
        if (balance == null || balance.compareTo(price) < 0) {
            // 专属错误码 2101，调用方可程序化识别并引导充值
            throw new BusinessException(CodeEnum.OPEN_BALANCE_INSUFFICIENT, balance, price);
        }
    }

    /** 成功调用：扣费 + 流水 + 调用日志；并发扣到余额不足时按免费记录（极小概率透支，可接受） */
    @Transactional(rollbackFor = Exception.class)
    public void consume(BillingContext.CallCtx ctx) {
        BigDecimal price = ctx.getPrice() == null ? ZERO : ctx.getPrice();
        BigDecimal cost = ZERO;
        if (price.signum() > 0 && userMapper.deduct(ctx.getUserId(), price) > 0) {
            cost = price;
            BigDecimal balanceAfter = userMapper.selectBalance(ctx.getUserId());
            authService.saveTx(ctx.getUserId(), "CONSUME", price.negate(), balanceAfter,
                    ctx.getProductCode() + " " + ctx.getPath(), null);
        }
        insertLog(ctx, 1, cost);
    }

    /** 失败/免费调用：仅记日志 */
    @Transactional(rollbackFor = Exception.class)
    public void logCall(BillingContext.CallCtx ctx, boolean success) {
        insertLog(ctx, success ? 1 : 0, ZERO);
    }

    /** 管理员充值（正）/调减（负，结果不得为负） */
    @Transactional(rollbackFor = Exception.class)
    public BigDecimal topUp(Long operatorId, Long userId, BigDecimal amount, String remark) {
        if (amount.signum() == 0) {
            throw new BusinessException("金额不能为 0");
        }
        if (userMapper.selectById(userId) == null) {
            throw new BusinessException("用户不存在");
        }
        int rows = userMapper.addBalance(userId, amount);
        if (rows == 0) {
            throw new BusinessException("调减后余额不能为负，请减小金额");
        }
        BigDecimal balanceAfter = userMapper.selectBalance(userId);
        String type = amount.signum() > 0 ? "RECHARGE" : "ADJUST";
        authService.saveTx(userId, type, amount, balanceAfter, remark, operatorId);
        log.info("[platform] 管理员 {} 给用户 {} {} {} 元（备注：{}）", operatorId, userId,
                amount.signum() > 0 ? "充值" : "调减", amount.abs(), remark);
        return balanceAfter;
    }

    private void insertLog(BillingContext.CallCtx ctx, int success, BigDecimal cost) {
        ApiCallLogDO logDO = new ApiCallLogDO();
        logDO.setUserId(ctx.getUserId());
        logDO.setKeyId(ctx.getKeyId());
        logDO.setProductCode(ctx.getProductCode());
        logDO.setMethod(ctx.getMethod());
        logDO.setPath(ctx.getPath());
        logDO.setClientIp(ctx.getClientIp());
        logDO.setSuccess(success);
        logDO.setCost(cost);
        logDO.setLatencyMs((int) ((System.nanoTime() - ctx.getStartNanos()) / 1_000_000));
        logDO.setCreateTime(LocalDateTime.now());
        callLogMapper.insert(logDO);
        ctx.setLogged(true);
    }
}
