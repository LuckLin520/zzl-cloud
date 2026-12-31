package com.zzl.geo.platform.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.zzl.geo.mapper.ApiCallLogMapper;
import com.zzl.geo.mapper.ApiKeyMapper;
import com.zzl.geo.mapper.ApiUserMapper;
import com.zzl.geo.mapper.BalanceTxMapper;
import com.zzl.geo.model.entity.ApiCallLogDO;
import com.zzl.geo.model.entity.ApiKeyDO;
import com.zzl.geo.model.entity.BalanceTxDO;
import com.zzl.geo.model.vo.PageVO;
import com.zzl.geo.platform.model.vo.CallLogVO;
import com.zzl.geo.platform.model.vo.DailyStatVO;
import com.zzl.geo.platform.model.vo.OverviewVO;
import com.zzl.geo.platform.model.vo.ProductStatVO;
import com.zzl.geo.platform.model.vo.TxVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 控制台统计：概览/按日/按接口/流水/调用明细（userId 为空时由管理端复用为全平台口径）。
 */
@Service
@RequiredArgsConstructor
public class StatsService {

    private final ApiCallLogMapper callLogMapper;
    private final ApiUserMapper userMapper;
    private final ApiKeyMapper keyMapper;
    private final BalanceTxMapper txMapper;

    public OverviewVO overview(Long userId) {
        OverviewVO vo = new OverviewVO();
        vo.setBalance(userMapper.selectBalance(userId));
        vo.setTodayCalls(callLogMapper.selectCount(Wrappers.<ApiCallLogDO>lambdaQuery()
                .eq(ApiCallLogDO::getUserId, userId)
                .ge(ApiCallLogDO::getCreateTime, LocalDate.now().atStartOfDay())));
        vo.setTotalCalls(callLogMapper.selectCount(Wrappers.<ApiCallLogDO>lambdaQuery()
                .eq(ApiCallLogDO::getUserId, userId)));
        vo.setTodayCost(callLogMapper.sumCost(userId, LocalDate.now().atStartOfDay().toString()));
        vo.setTotalCost(callLogMapper.sumCost(userId, "1970-01-01"));
        vo.setKeyCount(keyMapper.selectCount(Wrappers.<ApiKeyDO>lambdaQuery().eq(ApiKeyDO::getUserId, userId)));
        return vo;
    }

    public List<DailyStatVO> daily(Long userId, int days) {
        return callLogMapper.sumDaily(userId, LocalDate.now().minusDays(days - 1L).atStartOfDay().toString());
    }

    public List<ProductStatVO> byProduct(Long userId, int days) {
        return callLogMapper.sumByProduct(userId, LocalDate.now().minusDays(days - 1L).atStartOfDay().toString());
    }

    public PageVO<TxVO> transactions(Long userId, long pageNum, long pageSize) {
        Page<BalanceTxDO> page = txMapper.selectPage(new Page<>(pageNum, pageSize),
                Wrappers.<BalanceTxDO>lambdaQuery()
                        .eq(BalanceTxDO::getUserId, userId)
                        .orderByDesc(BalanceTxDO::getCreateTime));
        List<TxVO> records = page.getRecords().stream().map(t -> {
            TxVO vo = new TxVO();
            vo.setId(t.getId());
            vo.setType(t.getType());
            vo.setAmount(t.getAmount());
            vo.setBalanceAfter(t.getBalanceAfter());
            vo.setRemark(t.getRemark());
            vo.setCreateTime(t.getCreateTime());
            return vo;
        }).toList();
        return PageVO.of(page.getTotal(), pageNum, pageSize, records);
    }

    public PageVO<CallLogVO> callLogs(Long userId, Long keyId, long pageNum, long pageSize) {
        Page<ApiCallLogDO> page = callLogMapper.selectPage(new Page<>(pageNum, pageSize),
                Wrappers.<ApiCallLogDO>lambdaQuery()
                        .eq(userId != null, ApiCallLogDO::getUserId, userId)
                        .eq(keyId != null, ApiCallLogDO::getKeyId, keyId)
                        .orderByDesc(ApiCallLogDO::getId));
        Map<Long, String> keyNames = keyNamesOf(page.getRecords());
        List<CallLogVO> records = page.getRecords().stream().map(l -> {
            CallLogVO vo = new CallLogVO();
            vo.setId(l.getId());
            vo.setKeyId(l.getKeyId());
            vo.setKeyName(keyNames.get(l.getKeyId()));
            vo.setProductCode(l.getProductCode());
            vo.setMethod(l.getMethod());
            vo.setPath(l.getPath());
            vo.setClientIp(l.getClientIp());
            vo.setSuccess(l.getSuccess());
            vo.setCost(l.getCost());
            vo.setLatencyMs(l.getLatencyMs());
            vo.setCreateTime(l.getCreateTime());
            return vo;
        }).toList();
        return PageVO.of(page.getTotal(), pageNum, pageSize, records);
    }

    private Map<Long, String> keyNamesOf(List<ApiCallLogDO> logs) {
        List<Long> keyIds = logs.stream().map(ApiCallLogDO::getKeyId).filter(Objects::nonNull).distinct().toList();
        if (keyIds.isEmpty()) {
            return Map.of();
        }
        return keyMapper.selectBatchIds(keyIds).stream()
                .collect(Collectors.toMap(ApiKeyDO::getId, ApiKeyDO::getName, (a, b) -> a));
    }
}
