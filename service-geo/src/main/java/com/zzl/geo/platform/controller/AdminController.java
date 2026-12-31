package com.zzl.geo.platform.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.zzl.commonbase.utils.R;
import com.zzl.geo.model.entity.ApiProductDO;
import com.zzl.geo.model.vo.PageVO;
import com.zzl.geo.platform.model.dto.StatusDTO;
import com.zzl.geo.platform.model.dto.TopUpDTO;
import com.zzl.geo.platform.model.dto.UpdateProductDTO;
import com.zzl.geo.platform.model.vo.AdminOverviewVO;
import com.zzl.geo.platform.model.vo.AdminUserVO;
import com.zzl.geo.platform.model.vo.ApiKeyVO;
import com.zzl.geo.platform.model.vo.CallLogVO;
import com.zzl.geo.platform.model.vo.DailyStatVO;
import com.zzl.geo.platform.model.vo.OverviewVO;
import com.zzl.geo.platform.model.vo.ProductStatVO;
import com.zzl.geo.platform.model.vo.TxVO;
import com.zzl.geo.platform.service.AdminService;
import com.zzl.geo.platform.service.StatsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

/**
 * 管理端（ADMIN 角色）：平台概览/用户管理/手动充值/Key 管理/商品定价。
 */
@Tag(name = "管理端")
@RestController
@RequestMapping("/portal/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;
    private final StatsService statsService;

    @PostMapping("/overview")
    @Operation(summary = "平台概览")
    public R<AdminOverviewVO> overview() {
        return R.ok(adminService.overview());
    }

    @PostMapping("/stats/daily")
    @Operation(summary = "全平台按日调用统计")
    public R<List<DailyStatVO>> dailyStats(@RequestParam(defaultValue = "30") int days) {
        return R.ok(statsService.daily(null, Math.min(Math.max(days, 1), 90)));
    }

    // ---------------- 用户 ----------------

    @PostMapping("/users")
    @Operation(summary = "用户分页（keyword 匹配用户名/昵称）")
    public R<PageVO<AdminUserVO>> users(@RequestParam(required = false) String keyword,
                                        @RequestParam(defaultValue = "1") long pageNum,
                                        @RequestParam(defaultValue = "20") long pageSize) {
        return R.ok(adminService.users(keyword, pageNum, Math.min(pageSize, 100)));
    }

    @PostMapping("/users/{id}/topup")
    @Operation(summary = "手动充值/调减余额", description = "amount 正数充值、负数调减；备注记录收款凭证")
    public R<BigDecimal> topUp(@PathVariable Long id, @Valid @RequestBody TopUpDTO dto) {
        return R.ok(adminService.topUp(StpUtil.getLoginIdAsLong(), id, dto.getAmount(), dto.getRemark()));
    }

    @PutMapping("/users/{id}/status")
    @Operation(summary = "启停用户（禁用即踢下线）")
    public R<Void> updateUserStatus(@PathVariable Long id, @Valid @RequestBody StatusDTO dto) {
        adminService.updateUserStatus(id, dto.getStatus());
        return R.ok();
    }

    @PostMapping("/users/{id}/overview")
    @Operation(summary = "指定用户消耗概览（余额/今日与累计调用消费）")
    public R<OverviewVO> userOverview(@PathVariable Long id) {
        return R.ok(statsService.overview(id));
    }

    @PostMapping("/users/{id}/stats/daily")
    @Operation(summary = "指定用户按日调用统计")
    public R<List<DailyStatVO>> userDailyStats(@PathVariable Long id,
                                              @RequestParam(defaultValue = "30") int days) {
        return R.ok(statsService.daily(id, Math.min(Math.max(days, 1), 90)));
    }

    @PostMapping("/users/{id}/stats/products")
    @Operation(summary = "指定用户按接口调用统计")
    public R<List<ProductStatVO>> userProductStats(@PathVariable Long id,
                                                   @RequestParam(defaultValue = "30") int days) {
        return R.ok(statsService.byProduct(id, Math.min(Math.max(days, 1), 90)));
    }

    @PostMapping("/users/{id}/transactions")
    @Operation(summary = "指定用户余额流水分页")
    public R<PageVO<TxVO>> userTransactions(@PathVariable Long id,
                                            @RequestParam(defaultValue = "1") long pageNum,
                                            @RequestParam(defaultValue = "10") long pageSize) {
        return R.ok(statsService.transactions(id, pageNum, Math.min(pageSize, 100)));
    }

    @PostMapping("/users/{id}/call-logs")
    @Operation(summary = "指定用户调用明细分页（可按 Key 过滤）")
    public R<PageVO<CallLogVO>> userCallLogs(@PathVariable Long id,
                                             @RequestParam(defaultValue = "1") long pageNum,
                                             @RequestParam(defaultValue = "20") long pageSize,
                                             @RequestParam(required = false) Long keyId) {
        return R.ok(statsService.callLogs(id, keyId, pageNum, Math.min(pageSize, 100)));
    }

    // ---------------- API Key ----------------

    @PostMapping("/keys")
    @Operation(summary = "全平台 Key 分页（可按用户名模糊过滤）")
    public R<PageVO<ApiKeyVO>> keys(@RequestParam(required = false) String username,
                                    @RequestParam(defaultValue = "1") long pageNum,
                                    @RequestParam(defaultValue = "20") long pageSize) {
        return R.ok(adminService.keys(username, pageNum, Math.min(pageSize, 100)));
    }

    @PutMapping("/keys/{id}/status")
    @Operation(summary = "启停任意 API Key")
    public R<Void> updateKeyStatus(@PathVariable Long id, @Valid @RequestBody StatusDTO dto) {
        adminService.updateKeyStatus(id, dto.getStatus());
        return R.ok();
    }

    // ---------------- 商品定价 ----------------

    @PostMapping("/products")
    @Operation(summary = "商品列表（含下架）")
    public R<List<ApiProductDO>> products() {
        return R.ok(adminService.products());
    }

    @PutMapping("/products/{id}")
    @Operation(summary = "更新商品定价/文案/上下架（即时生效）")
    public R<Void> updateProduct(@PathVariable Long id, @Valid @RequestBody UpdateProductDTO dto) {
        adminService.updateProduct(id, dto);
        return R.ok();
    }

    // ---------------- 调用日志 ----------------

    @PostMapping("/call-logs")
    @Operation(summary = "全平台调用明细分页")
    public R<PageVO<CallLogVO>> callLogs(@RequestParam(defaultValue = "1") long pageNum,
                                         @RequestParam(defaultValue = "20") long pageSize,
                                         @RequestParam(required = false) Long userId,
                                         @RequestParam(required = false) Long keyId) {
        return R.ok(statsService.callLogs(userId, keyId, pageNum, Math.min(pageSize, 100)));
    }
}
