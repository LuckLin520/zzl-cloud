package com.zzl.paytest.service.impl;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zzl.commonbase.exception.BusinessException;
import com.zzl.commonbase.utils.R;
import com.zzl.paytest.config.PayPalProperties;
import com.zzl.paytest.mapper.PayTestSubscriptionMapper;
import com.zzl.paytest.mapper.PayTestSubscriptionTxnMapper;
import com.zzl.paytest.model.dto.QuerySubscriptionDTO;
import com.zzl.paytest.model.dto.SubscriptionActionDTO;
import com.zzl.paytest.model.dto.SyncSubscriptionDTO;
import com.zzl.paytest.model.entity.PayTestSubscriptionDO;
import com.zzl.paytest.model.entity.PayTestSubscriptionTxnDO;
import com.zzl.paytest.model.enums.SubscriptionStatusEnum;
import com.zzl.paytest.model.vo.SubPlanVO;
import com.zzl.paytest.model.vo.SubSdkConfigVO;
import com.zzl.paytest.model.vo.SubscriptionDetailVO;
import com.zzl.paytest.model.vo.SubscriptionTxnVO;
import com.zzl.paytest.paypal.PayPalApiClient;
import com.zzl.paytest.paypal.PayPalApiException;
import com.zzl.paytest.paypal.PayPalPlanResp;
import com.zzl.paytest.paypal.PayPalSubscriptionResp;
import com.zzl.paytest.paypal.PayPalSubscriptionTxnResp;
import com.zzl.paytest.service.PayTestSubscriptionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * 订阅同步与查询实现。
 * <p>
 * 订阅由前端 JS SDK 创建（createSubscription），服务端只负责按 subscriptionId 回读状态并落库，
 * 不自行推算下次扣款时间与金额。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PayTestSubscriptionServiceImpl implements PayTestSubscriptionService {

    private static final String SUBSCRIPTION_NO_PREFIX = "PS";

    private static final String PLAN_CODE_MONTHLY = "MONTHLY";

    private static final String PLAN_CODE_DAILY_TEST = "DAILY_TEST";

    private static final int TXN_LIST_LIMIT = 50;

    private static final int TXN_QUERY_DAYS_BEFORE_START = 1;

    private static final String DEFAULT_SUSPEND_REASON = "商户在测试页手动暂停";

    private static final String DEFAULT_ACTIVATE_REASON = "商户在测试页手动恢复";

    private static final String DEFAULT_CANCEL_REASON = "商户在测试页手动取消";

    /** PayPal 交易查询只接受带秒的 UTC 时间，形如 2026-09-24T00:00:00Z */
    private static final DateTimeFormatter PAYPAL_UTC_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'").withZone(ZoneOffset.UTC);

    private final PayTestSubscriptionMapper payTestSubscriptionMapper;

    private final PayTestSubscriptionTxnMapper payTestSubscriptionTxnMapper;

    private final PayPalApiClient payPalApiClient;

    private final PayPalProperties properties;

    @Override
    public SubSdkConfigVO getSdkConfig() {
        checkPlanConfigured();
        String currency = firstAllowedCurrency();

        SubSdkConfigVO vo = new SubSdkConfigVO();
        vo.setClientId(properties.getClientId());
        vo.setCurrency(currency);
        vo.setEnvironment(properties.getEnvironment());
        vo.setBrandName(properties.getBrandName());
        vo.setSdkUrl("https://www.paypal.com/sdk/js?client-id=" + properties.getClientId()
                + "&currency=" + currency
                + "&intent=subscription&vault=true&components=buttons&locale=zh_CN");

        List<SubPlanVO> plans = new ArrayList<>();
        plans.add(toPlanVO(PLAN_CODE_MONTHLY, properties.getSubscriptionPlanId()));
        plans.add(toPlanVO(PLAN_CODE_DAILY_TEST, properties.getSubscriptionTestPlanId()));
        vo.setPlans(plans);
        return vo;
    }

    @Override
    public SubscriptionDetailVO syncSubscription(SyncSubscriptionDTO dto) {
        PayPalSubscriptionResp resp = paypalCall("查询订阅",
                () -> payPalApiClient.getSubscription(dto.getSubscriptionId()));

        PayTestSubscriptionDO record = findBySubscriptionId(dto.getSubscriptionId());
        boolean created = record == null;
        if (created) {
            record = new PayTestSubscriptionDO();
            record.setSubscriptionNo(generateSubscriptionNo());
            record.setSubscriptionId(StringUtils.hasText(resp.getId()) ? resp.getId() : dto.getSubscriptionId());
        }

        applyPaypalState(record, resp);
        syncTransactions(record);

        if (StringUtils.hasText(dto.getPlanCode())) {
            record.setPlanCode(dto.getPlanCode());
        } else if (created) {
            record.setPlanCode(resolvePlanCode(resp.getPlanId()));
        }
        if (StringUtils.hasText(dto.getRemark())) {
            record.setRemark(dto.getRemark());
        }
        record.setLastSyncTime(LocalDateTime.now());

        if (created) {
            payTestSubscriptionMapper.insert(record);
        } else {
            payTestSubscriptionMapper.updateById(record);
        }

        log.info("[PayTest] 订阅{} subscriptionId={} status={} nextBillingTime={} lastPaymentTime={}",
                created ? "落库" : "更新", record.getSubscriptionId(), record.getStatus(),
                record.getNextBillingTime(), record.getLastPaymentTime());
        return toDetailVO(record);
    }

    @Override
    public SubscriptionDetailVO getSubscription(QuerySubscriptionDTO dto) {
        if (!StringUtils.hasText(dto.getSubscriptionId()) && !StringUtils.hasText(dto.getSubscriptionNo())) {
            throw new BusinessException(R.error("subscriptionId 与 subscriptionNo 至少传一个"));
        }
        if (Boolean.TRUE.equals(dto.getSyncFromPaypal())) {
            String subscriptionId = dto.getSubscriptionId();
            if (!StringUtils.hasText(subscriptionId)) {
                PayTestSubscriptionDO local = findBySubscriptionNo(dto.getSubscriptionNo());
                if (local == null) {
                    throw new BusinessException(R.error("订阅不存在"));
                }
                subscriptionId = local.getSubscriptionId();
            }
            SyncSubscriptionDTO sync = new SyncSubscriptionDTO();
            sync.setSubscriptionId(subscriptionId);
            return syncSubscription(sync);
        }

        PayTestSubscriptionDO record = StringUtils.hasText(dto.getSubscriptionId())
                ? findBySubscriptionId(dto.getSubscriptionId())
                : findBySubscriptionNo(dto.getSubscriptionNo());
        if (record == null) {
            throw new BusinessException(R.error("订阅不存在"));
        }
        return toDetailVO(record);
    }

    @Override
    public List<SubscriptionDetailVO> listSubscriptions(Integer limit) {
        int size = (limit == null || limit <= 0 || limit > 100) ? 20 : limit;
        List<PayTestSubscriptionDO> records = payTestSubscriptionMapper.selectList(
                new LambdaQueryWrapper<PayTestSubscriptionDO>()
                        .orderByDesc(PayTestSubscriptionDO::getCreateTime)
                        .last("limit " + size));
        return records.stream().map(this::toDetailVO).toList();
    }

    @Override
    public SubscriptionDetailVO suspendSubscription(SubscriptionActionDTO dto) {
        String subscriptionId = dto.getSubscriptionId();
        paypalRun("暂停订阅", () -> payPalApiClient.suspendSubscription(
                subscriptionId, reasonOrDefault(dto, DEFAULT_SUSPEND_REASON)));
        log.info("[PayTest] 订阅 {} 已暂停", subscriptionId);
        return refreshSubscription(subscriptionId);
    }

    @Override
    public SubscriptionDetailVO activateSubscription(SubscriptionActionDTO dto) {
        String subscriptionId = dto.getSubscriptionId();
        paypalRun("恢复订阅", () -> payPalApiClient.activateSubscription(
                subscriptionId, reasonOrDefault(dto, DEFAULT_ACTIVATE_REASON)));
        log.info("[PayTest] 订阅 {} 已恢复", subscriptionId);
        return refreshSubscription(subscriptionId);
    }

    @Override
    public SubscriptionDetailVO cancelSubscription(SubscriptionActionDTO dto) {
        String subscriptionId = dto.getSubscriptionId();
        paypalRun("取消订阅", () -> payPalApiClient.cancelSubscription(
                subscriptionId, reasonOrDefault(dto, DEFAULT_CANCEL_REASON)));
        log.info("[PayTest] 订阅 {} 已取消", subscriptionId);
        return refreshSubscription(subscriptionId);
    }

    // ------------------------------------------------------------------ 内部方法

    /**
     * PayPalApiException 是 RuntimeException，不转成 BusinessException 的话，
     * 统一异常处理会把异常类名当成错误消息返回给前端。
     */
    private void paypalRun(String action, Runnable runnable) {
        try {
            runnable.run();
        } catch (PayPalApiException e) {
            throw new BusinessException(R.error("PayPal " + action + "失败：" + e.getMessage()));
        }
    }

    private <T> T paypalCall(String action, Supplier<T> supplier) {
        try {
            return supplier.get();
        } catch (PayPalApiException e) {
            throw new BusinessException(R.error("PayPal " + action + "失败：" + e.getMessage()));
        }
    }

    private String reasonOrDefault(SubscriptionActionDTO dto, String fallback) {
        return StringUtils.hasText(dto.getReason()) ? dto.getReason() : fallback;
    }

    /**
     * 状态变更后回读一次，把 PayPal 的最新状态与流水落库；本地缺记录时顺手补建。
     */
    private SubscriptionDetailVO refreshSubscription(String subscriptionId) {
        SyncSubscriptionDTO sync = new SyncSubscriptionDTO();
        sync.setSubscriptionId(subscriptionId);
        return syncSubscription(sync);
    }

    private void applyPaypalState(PayTestSubscriptionDO record, PayPalSubscriptionResp resp) {
        if (StringUtils.hasText(resp.getStatus())) {
            record.setStatus(resp.getStatus());
        }
        if (StringUtils.hasText(resp.getPlanId())) {
            record.setPlanId(resp.getPlanId());
        }
        record.setPayerEmail(resp.subscriberEmail());
        String payerName = resp.subscriberFullName();
        if (StringUtils.hasText(payerName)) {
            record.setPayerName(payerName);
        }
        if (resp.getSubscriber() != null && StringUtils.hasText(resp.getSubscriber().getPayerId())) {
            record.setPayerId(resp.getSubscriber().getPayerId());
        }
        LocalDateTime startTime = parseTime(resp.getStartTime());
        if (startTime != null) {
            record.setStartTime(startTime);
        }

        // 买家未授权时 PayPal 不返回 billing_info，此时保留本地已有值
        PayPalSubscriptionResp.BillingInfo info = resp.getBillingInfo();
        if (info == null) {
            return;
        }
        record.setNextBillingTime(parseTime(info.getNextBillingTime()));
        record.setFailedPayments(info.getFailedPaymentsCount());

        // 先用订阅详情里的最近扣款兜底，随后 syncTransactions 会用交易流水的 gross 覆盖
        PayPalSubscriptionResp.Amount amount = resp.lastPaymentAmount();
        if (amount != null && StringUtils.hasText(amount.getValue())) {
            record.setGrossAmount(new BigDecimal(amount.getValue()));
            if (StringUtils.hasText(amount.getCurrencyCode())) {
                record.setCurrency(amount.getCurrencyCode());
            }
        }
        if (info.getLastPayment() != null) {
            LocalDateTime lastPayTime = parseTime(info.getLastPayment().getTime());
            if (lastPayTime != null) {
                record.setLastPaymentTime(lastPayTime);
            }
        }
    }

    /**
     * 拉取该订阅的每期扣款流水并落库。
     * <p>
     * 订阅未激活时 PayPal 对该接口返回 404，按「暂无流水」处理，不阻断状态同步。
     */
    private void syncTransactions(PayTestSubscriptionDO record) {
        if (!StringUtils.hasText(record.getSubscriptionId())) {
            return;
        }
        LocalDateTime start = (record.getStartTime() == null ? LocalDateTime.now() : record.getStartTime())
                .minusDays(TXN_QUERY_DAYS_BEFORE_START);
        String startTime = toPayPalUtc(start);
        String endTime = toPayPalUtc(LocalDateTime.now().plusDays(1));

        PayPalSubscriptionTxnResp resp;
        try {
            resp = payPalApiClient.listSubscriptionTransactions(record.getSubscriptionId(), startTime, endTime);
        } catch (PayPalApiException | BusinessException e) {
            log.warn("[PayTest] 订阅 {} 流水同步失败（按暂无流水处理）：{}",
                    record.getSubscriptionId(), e.getMessage());
            return;
        }

        List<PayPalSubscriptionTxnResp.Txn> txns = resp.getTransactions() == null
                ? List.of() : resp.getTransactions();
        for (PayPalSubscriptionTxnResp.Txn txn : txns) {
            upsertTxn(record.getSubscriptionId(), txn);
        }
        applyLatestTxn(record);
    }

    private void upsertTxn(String subscriptionId, PayPalSubscriptionTxnResp.Txn txn) {
        if (!StringUtils.hasText(txn.getId())) {
            return;
        }
        PayTestSubscriptionTxnDO existing = payTestSubscriptionTxnMapper.selectOne(
                new LambdaQueryWrapper<PayTestSubscriptionTxnDO>()
                        .eq(PayTestSubscriptionTxnDO::getTransactionId, txn.getId()));

        PayTestSubscriptionTxnDO data = existing == null ? new PayTestSubscriptionTxnDO() : existing;
        data.setSubscriptionId(subscriptionId);
        data.setTransactionId(txn.getId());
        data.setStatus(txn.getStatus());

        PayPalSubscriptionTxnResp.AmountBreakdown breakdown = txn.getAmountWithBreakdown();
        if (breakdown != null) {
            data.setGrossAmount(amountValue(breakdown.getGrossAmount()));
            data.setFeeAmount(amountValue(breakdown.getFeeAmount()));
            data.setNetAmount(amountValue(breakdown.getNetAmount()));
            if (breakdown.getGrossAmount() != null
                    && StringUtils.hasText(breakdown.getGrossAmount().getCurrencyCode())) {
                data.setCurrency(breakdown.getGrossAmount().getCurrencyCode());
            }
        }
        data.setPayerEmail(txn.getPayerEmail());
        if (txn.getPayerName() != null) {
            data.setPayerName(txn.getPayerName().fullName());
        }
        data.setPayTime(parseTime(txn.getTime()));

        if (existing == null) {
            payTestSubscriptionTxnMapper.insert(data);
        } else {
            payTestSubscriptionTxnMapper.updateById(data);
        }
    }

    /**
     * 把最近一期流水的金额拆分回写到订阅主体，便于列表直接展示。
     */
    private void applyLatestTxn(PayTestSubscriptionDO record) {
        PayTestSubscriptionTxnDO latest = latestTxn(record.getSubscriptionId());
        if (latest == null) {
            return;
        }
        if (latest.getGrossAmount() != null) {
            record.setGrossAmount(latest.getGrossAmount());
        }
        record.setFeeAmount(latest.getFeeAmount());
        record.setNetAmount(latest.getNetAmount());
        if (StringUtils.hasText(latest.getCurrency())) {
            record.setCurrency(latest.getCurrency());
        }
        if (latest.getPayTime() != null) {
            record.setLastPaymentTime(latest.getPayTime());
        }
    }

    private PayTestSubscriptionTxnDO latestTxn(String subscriptionId) {
        List<PayTestSubscriptionTxnDO> list = payTestSubscriptionTxnMapper.selectList(
                new LambdaQueryWrapper<PayTestSubscriptionTxnDO>()
                        .eq(PayTestSubscriptionTxnDO::getSubscriptionId, subscriptionId)
                        .orderByDesc(PayTestSubscriptionTxnDO::getPayTime)
                        .last("limit 1"));
        return list.isEmpty() ? null : list.get(0);
    }

    private List<SubscriptionTxnVO> listTxns(String subscriptionId) {
        List<PayTestSubscriptionTxnDO> list = payTestSubscriptionTxnMapper.selectList(
                new LambdaQueryWrapper<PayTestSubscriptionTxnDO>()
                        .eq(PayTestSubscriptionTxnDO::getSubscriptionId, subscriptionId)
                        .orderByDesc(PayTestSubscriptionTxnDO::getPayTime)
                        .last("limit " + TXN_LIST_LIMIT));
        List<SubscriptionTxnVO> result = new ArrayList<>();
        for (PayTestSubscriptionTxnDO txn : list) {
            SubscriptionTxnVO vo = new SubscriptionTxnVO();
            vo.setTransactionId(txn.getTransactionId());
            vo.setStatus(txn.getStatus());
            vo.setGrossAmount(txn.getGrossAmount());
            vo.setFeeAmount(txn.getFeeAmount());
            vo.setNetAmount(txn.getNetAmount());
            vo.setCurrency(txn.getCurrency());
            vo.setPayerEmail(txn.getPayerEmail());
            vo.setPayerName(txn.getPayerName());
            vo.setPayTime(txn.getPayTime());
            result.add(vo);
        }
        return result;
    }

    private BigDecimal amountValue(PayPalSubscriptionTxnResp.Amount amount) {
        return amount == null || !StringUtils.hasText(amount.getValue())
                ? null : new BigDecimal(amount.getValue());
    }

    private String toPayPalUtc(LocalDateTime time) {
        return PAYPAL_UTC_TIME.format(time.atZone(ZoneId.systemDefault()).toInstant());
    }

    private SubPlanVO toPlanVO(String code, String planId) {
        PayPalPlanResp plan = paypalCall("查询套餐 " + planId, () -> payPalApiClient.getPlan(planId));
        SubPlanVO vo = new SubPlanVO();
        vo.setCode(code);
        vo.setPlanId(StringUtils.hasText(plan.getId()) ? plan.getId() : planId);
        vo.setName(plan.getName());
        vo.setStatus(plan.getStatus());
        vo.setPrice(plan.priceValue());
        vo.setCurrency(plan.currencyCode());

        PayPalPlanResp.BillingCycle cycle = plan.firstCycle();
        if (cycle != null && cycle.getFrequency() != null) {
            vo.setIntervalUnit(cycle.getFrequency().getIntervalUnit());
            vo.setIntervalCount(cycle.getFrequency().getIntervalCount());
            vo.setCycleLabel(cycleLabel(cycle.getFrequency()));
        }
        return vo;
    }

    private String cycleLabel(PayPalPlanResp.Frequency frequency) {
        String unit = frequency.getIntervalUnit() == null
                ? "" : frequency.getIntervalUnit().toUpperCase(Locale.ROOT);
        int count = frequency.getIntervalCount() == null ? 1 : frequency.getIntervalCount();
        String label = switch (unit) {
            case "DAY" -> "天";
            case "WEEK" -> "周";
            case "MONTH" -> "月";
            case "YEAR" -> "年";
            default -> unit;
        };
        return count <= 1 ? "每" + label : "每 " + count + " " + label;
    }

    private String resolvePlanCode(String planId) {
        if (!StringUtils.hasText(planId)) {
            return null;
        }
        if (planId.equals(properties.getSubscriptionPlanId())) {
            return PLAN_CODE_MONTHLY;
        }
        if (planId.equals(properties.getSubscriptionTestPlanId())) {
            return PLAN_CODE_DAILY_TEST;
        }
        return null;
    }

    private SubscriptionDetailVO toDetailVO(PayTestSubscriptionDO record) {
        SubscriptionDetailVO vo = new SubscriptionDetailVO();
        vo.setSubscriptionNo(record.getSubscriptionNo());
        vo.setSubscriptionId(record.getSubscriptionId());
        vo.setPlanId(record.getPlanId());
        vo.setPlanCode(record.getPlanCode());
        vo.setStatus(record.getStatus());
        vo.setStatusDesc(statusDesc(record.getStatus()));
        vo.setPayerEmail(record.getPayerEmail());
        vo.setPayerName(record.getPayerName());
        vo.setPayerId(record.getPayerId());
        vo.setCurrency(record.getCurrency());
        vo.setGrossAmount(record.getGrossAmount());
        vo.setFeeAmount(record.getFeeAmount());
        vo.setNetAmount(record.getNetAmount());
        vo.setTransactions(listTxns(record.getSubscriptionId()));
        vo.setNextBillingTime(record.getNextBillingTime());
        vo.setLastPaymentTime(record.getLastPaymentTime());
        vo.setFailedPayments(record.getFailedPayments());
        vo.setStartTime(record.getStartTime());
        vo.setLastSyncTime(record.getLastSyncTime());
        vo.setRemark(record.getRemark());
        vo.setCreateTime(record.getCreateTime());
        return vo;
    }

    private PayTestSubscriptionDO findBySubscriptionId(String subscriptionId) {
        return payTestSubscriptionMapper.selectOne(new LambdaQueryWrapper<PayTestSubscriptionDO>()
                .eq(PayTestSubscriptionDO::getSubscriptionId, subscriptionId));
    }

    private PayTestSubscriptionDO findBySubscriptionNo(String subscriptionNo) {
        return payTestSubscriptionMapper.selectOne(new LambdaQueryWrapper<PayTestSubscriptionDO>()
                .eq(PayTestSubscriptionDO::getSubscriptionNo, subscriptionNo));
    }

    private LocalDateTime parseTime(String isoTime) {
        if (!StringUtils.hasText(isoTime)) {
            return null;
        }
        try {
            return LocalDateTime.ofInstant(Instant.parse(isoTime), ZoneId.systemDefault());
        } catch (DateTimeParseException e) {
            log.warn("[PayTest] 无法解析 PayPal 时间：{}", isoTime);
            return null;
        }
    }

    private String statusDesc(String code) {
        for (SubscriptionStatusEnum item : SubscriptionStatusEnum.values()) {
            if (item.getCode().equals(code)) {
                return item.getDesc();
            }
        }
        return code;
    }

    private String generateSubscriptionNo() {
        return SUBSCRIPTION_NO_PREFIX + DateUtil.format(new Date(), "yyyyMMddHHmmss") + RandomUtil.randomNumbers(6);
    }

    private String firstAllowedCurrency() {
        return Arrays.stream(properties.getAllowedCurrencies().split(","))
                .map(s -> s.trim().toUpperCase(Locale.ROOT))
                .filter(StringUtils::hasText)
                .findFirst()
                .orElse("USD");
    }

    private void checkPlanConfigured() {
        if (!StringUtils.hasText(properties.getClientId())) {
            throw new BusinessException(R.error("未配置 paypal.client-id，订阅页无法加载 PayPal JS SDK"));
        }
        if (!StringUtils.hasText(properties.getSubscriptionPlanId())
                || !StringUtils.hasText(properties.getSubscriptionTestPlanId())) {
            throw new BusinessException(R.error(
                    "请先配置 paypal.subscription-plan-id 与 paypal.subscription-test-plan-id"));
        }
    }
}
