package com.zzl.geo.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.zzl.geo.mapper.CountryMapper;
import com.zzl.geo.model.entity.CountryDO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import jakarta.annotation.PostConstruct;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 国家内存缓存：250 条全量常驻（几 KB），IP 归属地增强查询零 DB 开销；
 * 行政区划导入完成后调用 {@link #reload()} 刷新。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CountryCache {

    private final CountryMapper countryMapper;

    private volatile Map<String, CountryDO> byIso2 = Map.of();

    private volatile Map<String, CountryDO> byIso3 = Map.of();

    @PostConstruct
    public void init() {
        reload();
    }

    public void reload() {
        List<CountryDO> all = countryMapper.selectList(Wrappers.emptyWrapper());
        Map<String, CountryDO> iso2 = new HashMap<>(all.size() * 2);
        Map<String, CountryDO> iso3 = new HashMap<>(all.size() * 2);
        for (CountryDO c : all) {
            if (StringUtils.hasText(c.getIso2())) {
                iso2.put(c.getIso2(), c);
            }
            if (StringUtils.hasText(c.getIso3())) {
                iso3.put(c.getIso3(), c);
            }
        }
        this.byIso2 = Map.copyOf(iso2);
        this.byIso3 = Map.copyOf(iso3);
        log.info("[geo-cache] 国家缓存已加载 {} 条", all.size());
    }

    /** 按 ISO2/ISO3 查国家，未命中返回 null */
    public CountryDO byAnyCode(String code) {
        if (!StringUtils.hasText(code)) {
            return null;
        }
        CountryDO c = byIso2.get(code);
        return c != null ? c : byIso3.get(code);
    }
}
