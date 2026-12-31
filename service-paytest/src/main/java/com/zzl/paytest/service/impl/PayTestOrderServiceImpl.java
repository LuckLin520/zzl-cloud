package com.zzl.paytest.service.impl;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zzl.commonbase.exception.BusinessException;
import com.zzl.commonbase.utils.R;
import com.zzl.paytest.config.PayPalProperties;
import com.zzl.paytest.mapper.PayTestOrderMapper;
import com.zzl.paytest.model.dto.CaptureOrderDTO;
import com.zzl.paytest.model.dto.CreateOrderDTO;
import com.zzl.paytest.model.dto.OrderItemDTO;
import com.zzl.paytest.model.dto.QueryOrderDTO;
import com.zzl.paytest.model.entity.PayTestOrderDO;
import com.zzl.paytest.model.enums.OrderStatusEnum;
import com.zzl.paytest.model.vo.CreateOrderVO;
import com.zzl.paytest.model.vo.OrderDetailVO;
import com.zzl.paytest.model.vo.SdkConfigVO;
import com.zzl.paytest.paypal.PayPalApiClient;
import com.zzl.paytest.paypal.PayPalApiException;
import com.zzl.paytest.paypal.PayPalOrderResp;
import com.zzl.paytest.service.PayTestOrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 弹窗支付的下单-捕获实现。
 * <p>
 * 刻意不加 {@code @Transactional}：每个方法只落一条 SQL，而 PayPal 调用是外部 HTTP，
 * 把数据库事务包在外部调用外面会长时间占用连接且无法回滚已发生的扣款，得不偿失。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PayTestOrderServiceImpl implements PayTestOrderService {

    private static final String ORDER_NO_PREFIX = "PT";

    private final PayTestOrderMapper payTestOrderMapper;

    private final PayPalApiClient payPalApiClient;

    private final PayPalProperties properties;

    private final ObjectMapper objectMapper;

    @Override
    public CreateOrderVO createOrder(CreateOrderDTO dto) {
        String currency = dto.getCurrency().trim().toUpperCase(Locale.ROOT);
        checkCurrency(currency);

        BigDecimal itemTotal = dto.getItems().stream()
                .map(OrderItemDTO::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal discount = scale(nvl(dto.getDiscountFee()));
        BigDecimal total = itemTotal.subtract(discount).setScale(2, RoundingMode.HALF_UP);

        if (total.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(R.error("订单应付总额必须大于 0，当前为 " + total.toPlainString()));
        }
        if (total.compareTo(properties.getMaxAmount()) > 0) {
            throw new BusinessException(R.error("测试保护：订单金额不能超过 " + properties.getMaxAmount().toPlainString()));
        }

        String orderNo = generateOrderNo();

        Map<String, Object> payload = buildCreatePayload(dto, orderNo, currency, itemTotal, discount, total);
        PayPalOrderResp resp;
        try {
            resp = payPalApiClient.createOrder(payload);
        } catch (PayPalApiException e) {
            throw new BusinessException(R.error("PayPal 创建订单失败：" + e.getMessage()));
        }

        PayTestOrderDO order = new PayTestOrderDO();
        order.setOrderNo(orderNo);
        order.setPaypalOrderId(resp.getId());
        order.setStatus(mapPaypalStatus(resp.getStatus(), OrderStatusEnum.CREATED.getCode()));
        order.setCurrency(currency);
        order.setItemTotal(itemTotal);
        order.setDiscountFee(discount);
        order.setGrossAmount(total);
        order.setItemsJson(serializeItems(dto.getItems()));
        order.setRemark(dto.getRemark());
        payTestOrderMapper.insert(order);

        log.info("[PayTest] 下单成功 orderNo={} paypalOrderId={} total={} {}",
                orderNo, resp.getId(), total.toPlainString(), currency);

        CreateOrderVO vo = new CreateOrderVO();
        vo.setOrderNo(order.getOrderNo());
        vo.setPaypalOrderId(order.getPaypalOrderId());
        vo.setStatus(order.getStatus());
        vo.setStatusDesc(statusDesc(order.getStatus()));
        vo.setCurrency(order.getCurrency());
        vo.setGrossAmount(order.getGrossAmount());
        vo.setCreateTime(order.getCreateTime());
        return vo;
    }

    @Override
    public OrderDetailVO captureOrder(CaptureOrderDTO dto) {
        PayTestOrderDO order = findByPaypalOrderId(dto.getPaypalOrderId());
        if (order == null) {
            throw new BusinessException(R.error("本地未找到订单，paypalOrderId=" + dto.getPaypalOrderId()));
        }

        // 幂等第一层：本地已 COMPLETED，直接返回
        if (OrderStatusEnum.COMPLETED.getCode().equals(order.getStatus())) {
            log.info("[PayTest] 订单 {} 已完成，幂等返回", order.getOrderNo());
            return toDetailVO(order);
        }

        PayPalOrderResp resp;
        try {
            resp = payPalApiClient.captureOrder(dto.getPaypalOrderId());
        } catch (PayPalApiException e) {
            if (e.isOrderAlreadyCaptured()) {
                // 幂等第二层：PayPal 侧已扣款（重复提交/网络重试），回读真实结果按成功处理
                log.warn("[PayTest] 订单 {} 在 PayPal 侧已被捕获，回读结果", order.getOrderNo());
                resp = payPalApiClient.getOrder(dto.getPaypalOrderId());
            } else {
                log.error("[PayTest] 订单 {} 捕获失败：{}", order.getOrderNo(), e.getMessage());
                markFailed(order, e.getMessage());
                throw new BusinessException(R.error("捕获付款失败：" + e.getMessage()));
            }
        }

        applyCaptureResult(order, resp, dto.getPayerId());
        payTestOrderMapper.updateById(order);

        log.info("[PayTest] 订单 {} 捕获结果 status={} captureId={} fee={} net={}",
                order.getOrderNo(), order.getStatus(), order.getTransactionId(),
                order.getFeeAmount(), order.getNetAmount());
        return toDetailVO(order);
    }

    @Override
    public OrderDetailVO getOrder(QueryOrderDTO dto) {
        if (!StringUtils.hasText(dto.getOrderNo()) && !StringUtils.hasText(dto.getPaypalOrderId())) {
            throw new BusinessException(R.error("orderNo 与 paypalOrderId 至少传一个"));
        }
        PayTestOrderDO order = StringUtils.hasText(dto.getOrderNo())
                ? findByOrderNo(dto.getOrderNo())
                : findByPaypalOrderId(dto.getPaypalOrderId());
        if (order == null) {
            throw new BusinessException(R.error("订单不存在"));
        }

        // 主动与 PayPal 对账：本地状态可能因弹窗中断而落后于 PayPal 实际状态
        if (Boolean.TRUE.equals(dto.getSyncFromPaypal()) && StringUtils.hasText(order.getPaypalOrderId())) {
            try {
                PayPalOrderResp resp = payPalApiClient.getOrder(order.getPaypalOrderId());
                if (OrderStatusEnum.COMPLETED.getCode().equals(mapPaypalStatus(resp.getStatus(), order.getStatus()))) {
                    applyCaptureResult(order, resp, null);
                    payTestOrderMapper.updateById(order);
                } else {
                    order.setStatus(mapPaypalStatus(resp.getStatus(), order.getStatus()));
                    payTestOrderMapper.updateById(order);
                }
            } catch (Exception e) {
                log.warn("[PayTest] 对账 PayPal 失败，返回本地状态：{}", e.getMessage());
            }
        }
        return toDetailVO(order);
    }

    @Override
    public List<OrderDetailVO> listOrders(Integer limit) {
        int size = (limit == null || limit <= 0 || limit > 100) ? 20 : limit;
        List<PayTestOrderDO> orders = payTestOrderMapper.selectList(
                new LambdaQueryWrapper<PayTestOrderDO>()
                        .orderByDesc(PayTestOrderDO::getCreateTime)
                        .last("limit " + size));
        return orders.stream().map(this::toDetailVO).toList();
    }

    // ------------------------------------------------------------------ 内部方法

    @Override
    public SdkConfigVO getSdkConfig() {
        if (!StringUtils.hasText(properties.getClientId())) {
            throw new BusinessException(R.error("未配置 paypal.client-id，弹窗支付无法加载 PayPal JS SDK"));
        }
        String currency = Arrays.stream(properties.getAllowedCurrencies().split(","))
                .map(s -> s.trim().toUpperCase(Locale.ROOT))
                .filter(StringUtils::hasText)
                .findFirst()
                .orElse("USD");

        SdkConfigVO vo = new SdkConfigVO();
        vo.setClientId(properties.getClientId());
        vo.setCurrency(currency);
        vo.setEnvironment(properties.getEnvironment());
        vo.setBrandName(properties.getBrandName());
        // 沙箱/生产由 client-id 自身决定，JS SDK 没有 environment 参数；
        // components=buttons 只加载按钮组件，locale 固定中文收银台。
        vo.setSdkUrl("https://www.paypal.com/sdk/js?client-id=" + properties.getClientId()
                + "&currency=" + currency
                + "&intent=capture&components=buttons&locale=zh_CN");
        return vo;
    }

    private Map<String, Object> buildCreatePayload(CreateOrderDTO dto, String orderNo, String currency,
                                                   BigDecimal itemTotal, BigDecimal discount, BigDecimal total) {
        Map<String, Object> amount = new LinkedHashMap<>();
        amount.put("currency_code", currency);
        amount.put("value", total.toPlainString());
        Map<String, Object> breakdown = new LinkedHashMap<>();
        breakdown.put("item_total", Map.of("currency_code", currency, "value", itemTotal.toPlainString()));
        breakdown.put("discount", Map.of("currency_code", currency, "value", discount.toPlainString()));
        amount.put("breakdown", breakdown);

        List<Map<String, Object>> items = new ArrayList<>();
        for (OrderItemDTO item : dto.getItems()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", item.getName());
            if (StringUtils.hasText(item.getDescription())) {
                row.put("description", item.getDescription());
            }
            row.put("quantity", String.valueOf(item.getQuantity()));
            row.put("unit_amount", Map.of("currency_code", currency,
                    "value", scale(item.getUnitAmount()).toPlainString()));
            row.put("category", "DIGITAL_GOODS");
            items.add(row);
        }

        Map<String, Object> purchaseUnit = new LinkedHashMap<>();
        purchaseUnit.put("reference_id", orderNo);
        if (StringUtils.hasText(dto.getRemark())) {
            purchaseUnit.put("description", dto.getRemark());
        }
        purchaseUnit.put("amount", amount);
        purchaseUnit.put("items", items);

        Map<String, Object> applicationContext = new LinkedHashMap<>();
        applicationContext.put("brand_name", properties.getBrandName());
        applicationContext.put("landing_page", "LOGIN");
        applicationContext.put("user_action", "PAY_NOW");
        // 虚拟商品不收集收货地址，否则收银台会要求买家填写
        applicationContext.put("shipping_preference", "NO_SHIPPING");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("intent", "CAPTURE");
        payload.put("purchase_units", List.of(purchaseUnit));
        payload.put("application_context", applicationContext);
        return payload;
    }

    private void applyCaptureResult(PayTestOrderDO order, PayPalOrderResp resp, String payerId) {
        order.setStatus(mapPaypalStatus(resp.getStatus(), OrderStatusEnum.COMPLETED.getCode()));

        PayPalOrderResp.Capture capture = resp.firstCapture();
        if (capture != null) {
            order.setTransactionId(capture.getId());
            if (capture.getAmount() != null && StringUtils.hasText(capture.getAmount().getValue())) {
                order.setGrossAmount(new BigDecimal(capture.getAmount().getValue()));
            }
        }

        PayPalOrderResp.Breakdown breakdown = resp.firstBreakdown();
        if (breakdown != null) {
            if (breakdown.getPaypalFee() != null && StringUtils.hasText(breakdown.getPaypalFee().getValue())) {
                order.setFeeAmount(new BigDecimal(breakdown.getPaypalFee().getValue()));
            }
            if (breakdown.getNetAmount() != null && StringUtils.hasText(breakdown.getNetAmount().getValue())) {
                order.setNetAmount(new BigDecimal(breakdown.getNetAmount().getValue()));
            }
        }

        if (resp.getPayer() != null) {
            order.setPayerId(StringUtils.hasText(payerId) ? payerId : resp.getPayer().getPayerId());
            order.setPayerEmail(resp.getPayer().getEmailAddress());
        } else if (StringUtils.hasText(payerId)) {
            order.setPayerId(payerId);
        }

        order.setPayTime(LocalDateTime.now());
        order.setFailReason(null);
    }

    private void markFailed(PayTestOrderDO order, String reason) {
        order.setStatus(OrderStatusEnum.FAILED.getCode());
        order.setFailReason(reason == null ? null : reason.substring(0, Math.min(reason.length(), 500)));
        payTestOrderMapper.updateById(order);
    }

    private OrderDetailVO toDetailVO(PayTestOrderDO order) {
        OrderDetailVO vo = new OrderDetailVO();
        vo.setOrderNo(order.getOrderNo());
        vo.setPaypalOrderId(order.getPaypalOrderId());
        vo.setStatus(order.getStatus());
        vo.setStatusDesc(statusDesc(order.getStatus()));
        vo.setCurrency(order.getCurrency());
        vo.setItemTotal(order.getItemTotal());
        vo.setDiscountFee(order.getDiscountFee());
        vo.setGrossAmount(order.getGrossAmount());
        vo.setItems(deserializeItems(order.getItemsJson()));
        vo.setPayerId(order.getPayerId());
        vo.setPayerEmail(order.getPayerEmail());
        vo.setTransactionId(order.getTransactionId());
        vo.setFeeAmount(order.getFeeAmount());
        vo.setNetAmount(order.getNetAmount());
        vo.setRemark(order.getRemark());
        vo.setFailReason(order.getFailReason());
        vo.setPayTime(order.getPayTime());
        vo.setCreateTime(order.getCreateTime());
        return vo;
    }

    private PayTestOrderDO findByOrderNo(String orderNo) {
        return payTestOrderMapper.selectOne(new LambdaQueryWrapper<PayTestOrderDO>()
                .eq(PayTestOrderDO::getOrderNo, orderNo));
    }

    private PayTestOrderDO findByPaypalOrderId(String paypalOrderId) {
        return payTestOrderMapper.selectOne(new LambdaQueryWrapper<PayTestOrderDO>()
                .eq(PayTestOrderDO::getPaypalOrderId, paypalOrderId));
    }

    private void checkCurrency(String currency) {
        List<String> allowed = Arrays.stream(properties.getAllowedCurrencies().split(","))
                .map(s -> s.trim().toUpperCase(Locale.ROOT))
                .filter(StringUtils::hasText)
                .toList();
        if (!allowed.contains(currency)) {
            throw new BusinessException(R.error("币种 " + currency + " 不在允许列表 " + allowed + " 内"));
        }
    }

    /**
     * PayPal 状态 → 本地状态；无法识别时保留原状态。
     */
    private String mapPaypalStatus(String paypalStatus, String current) {
        if (!StringUtils.hasText(paypalStatus)) {
            return current;
        }
        return switch (paypalStatus.toUpperCase(Locale.ROOT)) {
            case "CREATED" -> OrderStatusEnum.CREATED.getCode();
            case "APPROVED", "SAVED" -> OrderStatusEnum.APPROVED.getCode();
            case "COMPLETED" -> OrderStatusEnum.COMPLETED.getCode();
            case "VOIDED" -> OrderStatusEnum.CANCELLED.getCode();
            default -> current;
        };
    }

    private String statusDesc(String code) {
        for (OrderStatusEnum item : OrderStatusEnum.values()) {
            if (item.getCode().equals(code)) {
                return item.getDesc();
            }
        }
        return code;
    }

    private String generateOrderNo() {
        return ORDER_NO_PREFIX + DateUtil.format(new Date(), "yyyyMMddHHmmss") + RandomUtil.randomNumbers(6);
    }

    private String serializeItems(List<OrderItemDTO> items) {
        try {
            return objectMapper.writeValueAsString(items);
        } catch (Exception e) {
            log.warn("[PayTest] 商品明细序列化失败，落库为空：{}", e.getMessage());
            return null;
        }
    }

    private List<OrderItemDTO> deserializeItems(String json) {
        if (!StringUtils.hasText(json)) {
            return List.of();
        }
        try {
            OrderItemDTO[] arr = objectMapper.readValue(json, OrderItemDTO[].class);
            return Arrays.asList(arr);
        } catch (Exception e) {
            log.warn("[PayTest] 商品明细反序列化失败：{}", e.getMessage());
            return List.of();
        }
    }

    private BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private BigDecimal scale(BigDecimal value) {
        return nvl(value).setScale(2, RoundingMode.HALF_UP);
    }
}
