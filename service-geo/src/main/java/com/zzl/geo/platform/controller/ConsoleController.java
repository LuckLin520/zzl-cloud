package com.zzl.geo.platform.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.zzl.commonbase.utils.R;
import com.zzl.geo.model.vo.PageVO;
import com.zzl.geo.platform.model.dto.CreateKeyDTO;
import com.zzl.geo.platform.model.dto.StatusDTO;
import com.zzl.geo.platform.model.vo.ApiKeyCreatedVO;
import com.zzl.geo.platform.model.vo.ApiKeyVO;
import com.zzl.geo.platform.model.vo.CallLogVO;
import com.zzl.geo.platform.model.vo.DailyStatVO;
import com.zzl.geo.platform.model.vo.OverviewVO;
import com.zzl.geo.platform.model.vo.ProductStatVO;
import com.zzl.geo.platform.model.vo.TxVO;
import com.zzl.geo.platform.service.ApiKeyService;
import com.zzl.geo.platform.service.StatsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 用户控制台：API Key 管理、余额概览、调用统计、流水与明细。
 */
@Tag(name = "用户控制台")
@RestController
@RequestMapping("/portal")
@RequiredArgsConstructor
public class ConsoleController {

    private final ApiKeyService keyService;
    private final StatsService statsService;

    // ---------------- API Key ----------------

    @PostMapping("/keys/list")
    @Operation(summary = "我的 API Key 列表")
    public R<List<ApiKeyVO>> keys() {
        return R.ok(keyService.listByUser(StpUtil.getLoginIdAsLong()).stream().map(ApiKeyVO::of).toList());
    }

    @PostMapping("/keys")
    @Operation(summary = "创建 API Key", description = "明文仅本次返回，请立即保存")
    public R<ApiKeyCreatedVO> createKey(@Valid @RequestBody CreateKeyDTO dto) {
        return R.ok(keyService.create(StpUtil.getLoginIdAsLong(), dto.getName()));
    }

    @PutMapping("/keys/{id}/status")
    @Operation(summary = "启停 API Key")
    public R<Void> updateKeyStatus(@PathVariable Long id, @Valid @RequestBody StatusDTO dto) {
        keyService.updateStatus(StpUtil.getLoginIdAsLong(), id, dto.getStatus());
        return R.ok();
    }

    @DeleteMapping("/keys/{id}")
    @Operation(summary = "删除 API Key")
    public R<Void> deleteKey(@PathVariable Long id) {
        keyService.delete(StpUtil.getLoginIdAsLong(), id);
        return R.ok();
    }

    // ---------------- 统计与账单 ----------------

    @PostMapping("/overview")
    @Operation(summary = "控制台概览（余额/今日与累计调用消费）")
    public R<OverviewVO> overview() {
        return R.ok(statsService.overview(StpUtil.getLoginIdAsLong()));
    }

    @PostMapping("/stats/daily")
    @Operation(summary = "按日调用统计", description = "days 默认 30，最大 90")
    public R<List<DailyStatVO>> dailyStats(@RequestParam(defaultValue = "30") int days) {
        return R.ok(statsService.daily(StpUtil.getLoginIdAsLong(), Math.min(Math.max(days, 1), 90)));
    }

    @PostMapping("/stats/products")
    @Operation(summary = "按接口调用统计")
    public R<List<ProductStatVO>> productStats(@RequestParam(defaultValue = "30") int days) {
        return R.ok(statsService.byProduct(StpUtil.getLoginIdAsLong(), Math.min(Math.max(days, 1), 90)));
    }

    @PostMapping("/transactions")
    @Operation(summary = "余额流水分页")
    public R<PageVO<TxVO>> transactions(@RequestParam(defaultValue = "1") long pageNum,
                                        @RequestParam(defaultValue = "10") long pageSize) {
        return R.ok(statsService.transactions(StpUtil.getLoginIdAsLong(), pageNum, Math.min(pageSize, 100)));
    }

    @PostMapping("/call-logs")
    @Operation(summary = "调用明细分页（可按 Key 过滤）")
    public R<PageVO<CallLogVO>> callLogs(@RequestParam(defaultValue = "1") long pageNum,
                                         @RequestParam(defaultValue = "20") long pageSize,
                                         @RequestParam(required = false) Long keyId) {
        return R.ok(statsService.callLogs(StpUtil.getLoginIdAsLong(), keyId, pageNum, Math.min(pageSize, 100)));
    }
}
