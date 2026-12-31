package com.zzl.paytest.controller;

import com.zzl.commonbase.utils.R;
import com.zzl.paytest.model.dto.QuerySubscriptionDTO;
import com.zzl.paytest.model.dto.SubscriptionActionDTO;
import com.zzl.paytest.model.dto.SyncSubscriptionDTO;
import com.zzl.paytest.model.vo.SubSdkConfigVO;
import com.zzl.paytest.model.vo.SubscriptionDetailVO;
import com.zzl.paytest.service.PayTestSubscriptionService;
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
 * PayPal 测试订阅接口。
 * <p>
 * 订阅由前端 PayPal 按钮在弹窗内创建并授权，服务端只做状态回读与查询：
 * 弹窗内批准 → {@code onApprove} 拿到 subscriptionID → 调 {@code /sync} 落库 → 原地展示订阅详情。
 */
@Slf4j
@RestController
@RequestMapping("/paytest/sub")
@RequiredArgsConstructor
@Tag(name = "PayPal 测试订阅", description = "沙箱订阅（按周期自动扣款）测试接口")
public class PayPalSubscriptionController {

    private final PayTestSubscriptionService payTestSubscriptionService;

    @PostMapping("/sdk-config")
    @Operation(summary = "订阅页配置", description = "返回订阅版 JS SDK 地址与可选套餐（价格与周期取自 PayPal 侧 Plan）")
    public R<SubSdkConfigVO> sdkConfig() {
        return R.ok(payTestSubscriptionService.getSdkConfig());
    }

    @PostMapping("/sync")
    @Operation(summary = "同步订阅", description = "按 PayPal 订阅 ID 拉取最新状态并落库，本地无记录时新建")
    public R<SubscriptionDetailVO> sync(@RequestBody @Valid SyncSubscriptionDTO dto) {
        return R.ok(payTestSubscriptionService.syncSubscription(dto));
    }

    @PostMapping("/detail")
    @Operation(summary = "查询订阅详情", description = "支持按 subscriptionId 或 subscriptionNo 查询，可顺带向 PayPal 同步")
    public R<SubscriptionDetailVO> detail(@RequestBody @Valid QuerySubscriptionDTO dto) {
        return R.ok(payTestSubscriptionService.getSubscription(dto));
    }

    @PostMapping("/list")
    @Operation(summary = "最近订阅列表", description = "按创建时间倒序取最近 20 条")
    public R<List<SubscriptionDetailVO>> list() {
        return R.ok(payTestSubscriptionService.listSubscriptions(null));
    }

    @PostMapping("/suspend")
    @Operation(summary = "暂停订阅", description = "暂停期间不再扣款，可用 /activate 恢复")
    public R<SubscriptionDetailVO> suspend(@RequestBody @Valid SubscriptionActionDTO dto) {
        return R.ok(payTestSubscriptionService.suspendSubscription(dto));
    }

    @PostMapping("/activate")
    @Operation(summary = "恢复订阅", description = "恢复被暂停的订阅，恢复后继续按周期扣款")
    public R<SubscriptionDetailVO> activate(@RequestBody @Valid SubscriptionActionDTO dto) {
        return R.ok(payTestSubscriptionService.activateSubscription(dto));
    }

    @PostMapping("/cancel")
    @Operation(summary = "取消订阅", description = "终态，取消后无法恢复；返回取消后的最新状态")
    public R<SubscriptionDetailVO> cancel(@RequestBody @Valid SubscriptionActionDTO dto) {
        return R.ok(payTestSubscriptionService.cancelSubscription(dto));
    }
}
