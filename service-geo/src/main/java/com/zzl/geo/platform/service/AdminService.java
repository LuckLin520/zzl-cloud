package com.zzl.geo.platform.service;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.zzl.commonbase.exception.BusinessException;
import com.zzl.geo.mapper.ApiCallLogMapper;
import com.zzl.geo.mapper.ApiKeyMapper;
import com.zzl.geo.mapper.ApiProductMapper;
import com.zzl.geo.mapper.ApiUserMapper;
import com.zzl.geo.mapper.BalanceTxMapper;
import com.zzl.geo.model.entity.ApiCallLogDO;
import com.zzl.geo.model.entity.ApiKeyDO;
import com.zzl.geo.model.entity.ApiProductDO;
import com.zzl.geo.model.entity.ApiUserDO;
import com.zzl.geo.model.entity.BalanceTxDO;
import com.zzl.geo.model.vo.PageVO;
import com.zzl.geo.platform.model.dto.UpdateProductDTO;
import com.zzl.geo.platform.model.vo.AdminOverviewVO;
import com.zzl.geo.platform.model.vo.AdminUserVO;
import com.zzl.geo.platform.model.vo.ApiKeyVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 管理端：平台概览/用户管理/手动充值/Key 管理/商品定价。
 */
@Service
@RequiredArgsConstructor
public class AdminService {

    private final ApiUserMapper userMapper;
    private final ApiKeyMapper keyMapper;
    private final ApiProductMapper productMapper;
    private final ApiCallLogMapper callLogMapper;
    private final BalanceTxMapper txMapper;
    private final ProductService productService;
    private final BillingService billingService;
    private final AuthService authService;

    public AdminOverviewVO overview() {
        AdminOverviewVO vo = new AdminOverviewVO();
        vo.setUserCount(userMapper.selectCount(null));
        vo.setKeyCount(keyMapper.selectCount(null));
        vo.setTodayCalls(callLogMapper.selectCount(Wrappers.<ApiCallLogDO>lambdaQuery()
                .ge(ApiCallLogDO::getCreateTime, LocalDate.now().atStartOfDay())));
        vo.setTodayCost(callLogMapper.sumCost(null, LocalDate.now().atStartOfDay().toString()));
        vo.setTotalCost(callLogMapper.sumCost(null, "1970-01-01"));
        vo.setTotalRecharge(sumRecharge());
        return vo;
    }

    private BigDecimal sumRecharge() {
        return txMapper.selectList(Wrappers.<BalanceTxDO>lambdaQuery()
                        .eq(BalanceTxDO::getType, "RECHARGE")
                        .select(BalanceTxDO::getAmount))
                .stream().map(BalanceTxDO::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public PageVO<AdminUserVO> users(String keyword, long pageNum, long pageSize) {
        Page<ApiUserDO> page = userMapper.selectPage(new Page<>(pageNum, pageSize),
                Wrappers.<ApiUserDO>lambdaQuery()
                        .and(StringUtils.hasText(keyword), w -> w
                                .like(ApiUserDO::getUsername, keyword)
                                .or().like(ApiUserDO::getNickname, keyword))
                        .orderByDesc(ApiUserDO::getCreateTime));
        Map<Long, Long> keyCounts = keyMapper.selectList(Wrappers.<ApiKeyDO>lambdaQuery()
                        .in(ApiKeyDO::getUserId, page.getRecords().stream().map(ApiUserDO::getId).toList()))
                .stream().collect(Collectors.groupingBy(ApiKeyDO::getUserId, Collectors.counting()));
        List<AdminUserVO> records = page.getRecords().stream().map(u -> {
            AdminUserVO vo = new AdminUserVO();
            vo.setId(u.getId());
            vo.setUsername(u.getUsername());
            vo.setNickname(u.getNickname());
            vo.setRole(u.getRole());
            vo.setBalance(u.getBalance());
            vo.setStatus(u.getStatus());
            vo.setKeyCount(keyCounts.getOrDefault(u.getId(), 0L));
            vo.setCreateTime(u.getCreateTime());
            return vo;
        }).toList();
        return PageVO.of(page.getTotal(), pageNum, pageSize, records);
    }

    /** 手动充值/调减（在线支付暂未接入，由客服在后台操作） */
    @Transactional(rollbackFor = Exception.class)
    public BigDecimal topUp(Long operatorId, Long userId, BigDecimal amount, String remark) {
        return billingService.topUp(operatorId, userId, amount, remark);
    }

    /** 禁用时同步踢下线 */
    public void updateUserStatus(Long userId, Integer status) {
        ApiUserDO user = authService.requireUser(userId);
        if ("ADMIN".equals(user.getRole()) && status == 0) {
            throw new BusinessException("不能禁用管理员账号");
        }
        ApiUserDO update = new ApiUserDO();
        update.setId(userId);
        update.setStatus(status);
        update.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(update);
        if (status == 0) {
            StpUtil.logout(userId);
        }
    }

    /** 密钥分页：附带所属用户名，支持按用户名模糊过滤 */
    public PageVO<ApiKeyVO> keys(String username, long pageNum, long pageSize) {
        List<Long> userIds = null;
        if (StringUtils.hasText(username)) {
            userIds = userMapper.selectList(Wrappers.<ApiUserDO>lambdaQuery()
                            .like(ApiUserDO::getUsername, username)
                            .select(ApiUserDO::getId))
                    .stream().map(ApiUserDO::getId).toList();
            if (userIds.isEmpty()) {
                return PageVO.of(0, pageNum, pageSize, List.of());
            }
        }
        Page<ApiKeyDO> page = keyMapper.selectPage(new Page<>(pageNum, pageSize),
                Wrappers.<ApiKeyDO>lambdaQuery()
                        .in(userIds != null, ApiKeyDO::getUserId, userIds)
                        .orderByDesc(ApiKeyDO::getCreateTime));
        Map<Long, String> usernames = page.getRecords().isEmpty() ? Map.of()
                : userMapper.selectBatchIds(page.getRecords().stream()
                        .map(ApiKeyDO::getUserId).distinct().toList())
                .stream().collect(Collectors.toMap(ApiUserDO::getId, ApiUserDO::getUsername, (a, b) -> a));
        List<ApiKeyVO> records = page.getRecords().stream().map(k -> {
            ApiKeyVO vo = ApiKeyVO.of(k);
            vo.setUsername(usernames.get(k.getUserId()));
            return vo;
        }).toList();
        return PageVO.of(page.getTotal(), pageNum, pageSize, records);
    }

    public void updateKeyStatus(Long keyId, Integer status) {
        ApiKeyDO update = new ApiKeyDO();
        update.setId(keyId);
        update.setStatus(status);
        update.setUpdateTime(LocalDateTime.now());
        if (keyMapper.updateById(update) == 0) {
            throw new BusinessException("密钥不存在");
        }
    }

    public List<ApiProductDO> products() {
        return productService.listAll();
    }

    /** 改价/上下架/文案，保存后立即刷新内存商品缓存（对调用方即时生效） */
    public void updateProduct(Long id, UpdateProductDTO dto) {
        ApiProductDO product = productMapper.selectById(id);
        if (product == null) {
            throw new BusinessException("商品不存在");
        }
        if (dto.getPrice() != null) {
            product.setPrice(dto.getPrice());
        }
        if (dto.getEnabled() != null) {
            product.setEnabled(dto.getEnabled());
        }
        if (StringUtils.hasText(dto.getNameZh())) {
            product.setNameZh(dto.getNameZh());
        }
        if (StringUtils.hasText(dto.getNameEn())) {
            product.setNameEn(dto.getNameEn());
        }
        if (dto.getDescZh() != null) {
            product.setDescZh(dto.getDescZh());
        }
        if (dto.getDescEn() != null) {
            product.setDescEn(dto.getDescEn());
        }
        if (dto.getSort() != null) {
            product.setSort(dto.getSort());
        }
        product.setUpdateTime(LocalDateTime.now());
        productMapper.updateById(product);
        productService.reload();
    }
}
