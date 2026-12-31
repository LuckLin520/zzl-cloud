package com.zzl.geo.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.zzl.commonbase.exception.BusinessException;
import com.zzl.geo.common.LocalizedNames;
import com.zzl.geo.mapper.CityMapper;
import com.zzl.geo.mapper.CountryMapper;
import com.zzl.geo.mapper.StateMapper;
import com.zzl.geo.model.dto.CityQueryDTO;
import com.zzl.geo.model.dto.CountryDetailDTO;
import com.zzl.geo.model.dto.CountryQueryDTO;
import com.zzl.geo.model.dto.DivisionTreeDTO;
import com.zzl.geo.model.dto.StateQueryDTO;
import com.zzl.geo.model.entity.CityDO;
import com.zzl.geo.model.entity.CountryDO;
import com.zzl.geo.model.entity.StateDO;
import com.zzl.geo.model.vo.CityVO;
import com.zzl.geo.model.vo.CountryVO;
import com.zzl.geo.model.vo.PageVO;
import com.zzl.geo.model.vo.StateVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 全球行政区划查询实现（MyBatis-Plus 分页插件统一分页）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DivisionServiceImpl implements com.zzl.geo.service.DivisionService {

    private static final int MAX_PAGE_SIZE = 200;

    private final CountryMapper countryMapper;

    private final StateMapper stateMapper;

    private final CityMapper cityMapper;

    private final ObjectMapper objectMapper;

    @Override
    public PageVO<CountryVO> pageCountries(CountryQueryDTO dto) {
        List<String> prefs = prefsOf(dto.getLang());
        Page<CountryDO> page = page(dto.getPageNum(), dto.getPageSize());
        Page<CountryDO> result = countryMapper.selectPage(page, Wrappers.<CountryDO>lambdaQuery()
                .and(StringUtils.hasText(dto.getKeyword()), w -> {
                    String kw = dto.getKeyword().trim();
                    w.like(CountryDO::getName, kw)
                            .or().like(CountryDO::getNativeName, kw)
                            .or().like(CountryDO::getIso2, kw)
                            .or().like(CountryDO::getIso3, kw);
                })
                .eq(StringUtils.hasText(dto.getRegion()), CountryDO::getRegion, dto.getRegion())
                .eq(StringUtils.hasText(dto.getIso2()), CountryDO::getIso2, dto.getIso2())
                .orderByAsc(CountryDO::getId));
        return PageVO.of(result.getTotal(), result.getCurrent(), result.getSize(),
                result.getRecords().stream().map(c -> toVO(c, false, prefs)).toList());
    }

    @Override
    public CountryVO countryDetail(CountryDetailDTO dto) {
        if (!StringUtils.hasText(dto.getCode())) {
            throw new BusinessException("code 不能为空（支持 ISO2/ISO3）");
        }
        String c = dto.getCode().trim();
        CountryDO country = countryMapper.selectOne(Wrappers.<CountryDO>lambdaQuery()
                .and(w -> w.eq(CountryDO::getIso2, c).or().eq(CountryDO::getIso3, c))
                .last("LIMIT 1"));
        if (country == null) {
            throw new BusinessException("国家不存在：" + c);
        }
        return toVO(country, true, prefsOf(dto.getLang()));
    }

    @Override
    public PageVO<StateVO> pageStates(StateQueryDTO dto) {
        List<String> prefs = prefsOf(dto.getLang());
        Page<StateDO> page = page(dto.getPageNum(), dto.getPageSize());
        Page<StateDO> result = stateMapper.selectPage(page, Wrappers.<StateDO>lambdaQuery()
                .eq(StateDO::getCountryCode, dto.getCountryCode().trim().toUpperCase())
                .eq(StringUtils.hasText(dto.getType()), StateDO::getType, dto.getType())
                .and(StringUtils.hasText(dto.getKeyword()), w -> {
                    String kw = dto.getKeyword().trim();
                    w.like(StateDO::getName, kw).or().like(StateDO::getNativeName, kw);
                })
                .orderByAsc(StateDO::getName));
        return PageVO.of(result.getTotal(), result.getCurrent(), result.getSize(),
                result.getRecords().stream().map(s -> toVO(s, prefs)).toList());
    }

    @Override
    public PageVO<CityVO> pageCities(CityQueryDTO dto) {
        if (!StringUtils.hasText(dto.getCountryCode()) && !StringUtils.hasText(dto.getStateCode())) {
            throw new BusinessException("countryCode 与 stateCode 至少传一个（城市共 15 万+，避免全量翻页）");
        }
        List<String> prefs = prefsOf(dto.getLang());
        Page<CityDO> page = page(dto.getPageNum(), dto.getPageSize());
        Page<CityDO> result = cityMapper.selectPage(page, Wrappers.<CityDO>lambdaQuery()
                .eq(StringUtils.hasText(dto.getCountryCode()), CityDO::getCountryCode, upper(dto.getCountryCode()))
                .eq(StringUtils.hasText(dto.getStateCode()), CityDO::getStateCode, upper(dto.getStateCode()))
                .like(StringUtils.hasText(dto.getKeyword()), CityDO::getName, trimToNull(dto.getKeyword()))
                .orderByAsc(CityDO::getCountryCode)
                .orderByAsc(CityDO::getName));
        return PageVO.of(result.getTotal(), result.getCurrent(), result.getSize(),
                result.getRecords().stream().map(c -> toVO(c, prefs)).toList());
    }

    @Override
    public PageVO<StateVO> divisionTree(DivisionTreeDTO dto) {
        String countryCode = dto.getCountryCode().trim().toUpperCase();
        List<String> prefs = prefsOf(dto.getLang());
        List<StateDO> states = stateMapper.selectList(Wrappers.<StateDO>lambdaQuery()
                .eq(StateDO::getCountryCode, countryCode)
                .orderByAsc(StateDO::getName));
        List<StateVO> tree = states.stream().map(s -> toVO(s, prefs)).collect(Collectors.toList());
        if (Boolean.TRUE.equals(dto.getWithCities())) {
            Map<Long, List<CityVO>> citiesByState = cityMapper.selectList(Wrappers.<CityDO>lambdaQuery()
                            .eq(CityDO::getCountryCode, countryCode)
                            .orderByAsc(CityDO::getName))
                    .stream().map(c -> toVO(c, prefs))
                    .collect(Collectors.groupingBy(CityVO::getStateId));
            tree.forEach(s -> s.setCities(citiesByState.get(s.getId())));
        }
        return PageVO.of(tree.size(), 1, Math.max(tree.size(), 1), tree);
    }

    // ---------------- 组装 ----------------

    private CountryVO toVO(CountryDO c, boolean withExtras, List<String> prefs) {
        CountryVO vo = new CountryVO();
        vo.setId(c.getId());
        vo.setName(c.getName());
        vo.setIso2(c.getIso2());
        vo.setIso3(c.getIso3());
        vo.setNumericCode(c.getNumericCode());
        vo.setPhonecode(c.getPhonecode());
        vo.setCapital(c.getCapital());
        vo.setCurrency(c.getCurrency());
        vo.setCurrencyName(c.getCurrencyName());
        vo.setCurrencySymbol(c.getCurrencySymbol());
        vo.setTld(c.getTld());
        vo.setNativeName(c.getNativeName());
        vo.setRegion(c.getRegion());
        vo.setSubregion(c.getSubregion());
        vo.setNationality(c.getNationality());
        vo.setPopulation(c.getPopulation());
        vo.setGdp(c.getGdp());
        vo.setLatitude(c.getLatitude());
        vo.setLongitude(c.getLongitude());
        vo.setEmoji(c.getEmoji());
        vo.setLocalizedName(localized(c.getTranslations(), prefs, c.getName()));
        if (withExtras) {
            vo.setTimezones(parseList(c.getTimezones()));
            vo.setTranslations(parseMap(c.getTranslations()));
        }
        return vo;
    }

    private StateVO toVO(StateDO s, List<String> prefs) {
        StateVO vo = new StateVO();
        vo.setId(s.getId());
        vo.setCountryId(s.getCountryId());
        vo.setCountryCode(s.getCountryCode());
        vo.setCountryName(s.getCountryName());
        vo.setName(s.getName());
        vo.setStateCode(s.getStateCode());
        vo.setIso31662(s.getIso31662());
        vo.setNativeName(s.getNativeName());
        vo.setType(s.getType());
        vo.setLatitude(s.getLatitude());
        vo.setLongitude(s.getLongitude());
        vo.setTimezone(s.getTimezone());
        vo.setLocalizedName(localized(s.getTranslations(), prefs, s.getName()));
        return vo;
    }

    private CityVO toVO(CityDO c, List<String> prefs) {
        CityVO vo = new CityVO();
        vo.setId(c.getId());
        vo.setCountryId(c.getCountryId());
        vo.setCountryCode(c.getCountryCode());
        vo.setCountryName(c.getCountryName());
        vo.setStateId(c.getStateId());
        vo.setStateCode(c.getStateCode());
        vo.setStateName(c.getStateName());
        vo.setName(c.getName());
        vo.setLatitude(c.getLatitude());
        vo.setLongitude(c.getLongitude());
        vo.setTimezone(c.getTimezone());
        vo.setLocalizedName(localized(c.getTranslations(), prefs, c.getName()));
        return vo;
    }

    // ---------------- 多语言 ----------------

    /** 仅传 lang 时解析 translations 并按语言偏好取本地化名（回退英文名），未传 lang 返回 null（不返回该字段） */
    private String localized(String translationsJson, List<String> prefs, String fallbackName) {
        if (prefs == null) {
            return null;
        }
        String hit = LocalizedNames.pickName(parseMap(translationsJson), prefs);
        return hit != null ? hit : fallbackName;
    }

    private static List<String> prefsOf(String lang) {
        return StringUtils.hasText(lang) ? LocalizedNames.langPrefs(lang) : null;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> parseList(String json) {
        if (!StringUtils.hasText(json)) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, List.class);
        } catch (Exception e) {
            return List.of();
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, String> parseMap(String json) {
        if (!StringUtils.hasText(json)) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(json, Map.class);
        } catch (Exception e) {
            return Map.of();
        }
    }

    private static <E> Page<E> page(Integer pageNum, Integer pageSize) {
        return new Page<>(normalizePageNum(pageNum), normalizePageSize(pageSize));
    }

    private static long normalizePageNum(Integer pageNum) {
        return pageNum == null || pageNum < 1 ? 1 : pageNum;
    }

    private static long normalizePageSize(Integer pageSize) {
        if (pageSize == null || pageSize < 1) {
            return 20;
        }
        return Math.min(pageSize, MAX_PAGE_SIZE);
    }

    private static String upper(String code) {
        return trimToNull(code) == null ? null : trimToNull(code).toUpperCase();
    }

    private static String trimToNull(String s) {
        return StringUtils.hasText(s) ? s.trim() : null;
    }
}
