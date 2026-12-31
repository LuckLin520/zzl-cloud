package com.zzl.geo.platform.service;

import com.zzl.geo.mapper.ApiProductMapper;
import com.zzl.geo.model.entity.ApiProductDO;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 计费商品：全量常驻内存（个位数行），开放 API 调用路径零商品查询；
 * 管理端改价后 {@link #reload()} 立即生效，另有 5 分钟兜底刷新（防多实例/直接改库）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {

    private final ApiProductMapper productMapper;

    private volatile List<ApiProductDO> cache = List.of();

    private volatile Map<String, ApiProductDO> byRoute = Map.of();

    @PostConstruct
    public void init() {
        reload();
    }

//    @Scheduled(fixedDelay = 300_000, initialDelay = 300_000)
//    public void scheduledReload() {
//        reload();
//    }

    public synchronized void reload() {
        List<ApiProductDO> all = productMapper.selectList(null);
        this.cache = List.copyOf(all);
        this.byRoute = all.stream()
                .collect(Collectors.toUnmodifiableMap(p -> p.getMethod() + " " + p.getPath(), Function.identity()));
        log.info("[platform] 计费商品已加载 {} 条", all.size());
    }

    /** 按方法+路径精确匹配计费商品，未命中返回 null（不收费） */
    public ApiProductDO match(String method, String path) {
        return byRoute.get(method + " " + path);
    }

    /** 管理端商品列表（含下架） */
    public List<ApiProductDO> listAll() {
        return cache;
    }

    /** 门户展示：仅上架，按 sort 排序 */
    public List<ApiProductDO> listEnabled() {
        return cache.stream()
                .filter(p -> p.getEnabled() != null && p.getEnabled() == 1)
                .sorted(Comparator.comparing(p -> p.getSort() == null ? 0 : p.getSort()))
                .toList();
    }
}
