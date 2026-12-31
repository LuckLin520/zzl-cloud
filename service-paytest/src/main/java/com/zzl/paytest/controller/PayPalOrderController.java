package com.zzl.paytest.controller;

import com.zzl.commonbase.utils.R;
import com.zzl.paytest.model.dto.CaptureOrderDTO;
import com.zzl.paytest.model.dto.CreateOrderDTO;
import com.zzl.paytest.model.dto.QueryOrderDTO;
import com.zzl.paytest.model.vo.CreateOrderVO;
import com.zzl.paytest.model.vo.OrderDetailVO;
import com.zzl.paytest.model.vo.SdkConfigVO;
import com.zzl.paytest.service.PayTestOrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * PayPal 测试下单接口。
 * <p>
 * 闭环三步：{@code /create} 建单 → 买家在页面内弹窗中批准 →
 * 前端 JS 回调调 {@code /capture} 真正扣款 → 原地展示支付结果。
 */
@Slf4j
@RestController
@RequestMapping("/paytest/order")
@RequiredArgsConstructor
@Tag(name = "PayPal 测试下单", description = "沙箱弹窗支付闭环测试接口")
public class PayPalOrderController {

    private final PayTestOrderService payTestOrderService;

    @PostMapping("/create")
    @Operation(summary = "创建订单", description = "本地落单并调 PayPal 建单，返回 PayPal 订单 ID 供弹窗按钮使用")
    public R<CreateOrderVO> create(@RequestBody @Valid CreateOrderDTO dto) {
        return R.ok(payTestOrderService.createOrder(dto));
    }

    @PostMapping("/capture")
    @Operation(summary = "捕获付款", description = "弹窗内批准后调用，真正扣款；重复调用按幂等处理，返回已存在的结果")
    public R<OrderDetailVO> capture(@RequestBody @Valid CaptureOrderDTO dto) {
        return R.ok(payTestOrderService.captureOrder(dto));
    }

    @PostMapping("/detail")
    @Operation(summary = "查询订单详情", description = "支持按 orderNo 或 paypalOrderId 查询，可顺带向 PayPal 对账")
    public R<OrderDetailVO> detail(@RequestBody @Valid QueryOrderDTO dto) {
        return R.ok(payTestOrderService.getOrder(dto));
    }

    @PostMapping("/list")
    @Operation(summary = "最近订单列表", description = "按创建时间倒序取最近 20 条，便于本地排查")
    public R<List<OrderDetailVO>> list() {
        return R.ok(payTestOrderService.listOrders(null));
    }

    @PostMapping("/sdk-config")
    @Operation(summary = "弹窗支付配置", description = "返回 clientId 与 JS SDK 地址，供页面内弹窗支付使用（只下发公开的 clientId）")
    public R<SdkConfigVO> sdkConfig() {
        return R.ok(payTestOrderService.getSdkConfig());
    }
}
