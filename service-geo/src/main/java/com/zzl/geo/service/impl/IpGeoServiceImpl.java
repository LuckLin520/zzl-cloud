package com.zzl.geo.service.impl;

import com.maxmind.geoip2.DatabaseReader;
import com.maxmind.geoip2.exception.AddressNotFoundException;
import com.maxmind.geoip2.model.AsnResponse;
import com.maxmind.geoip2.model.CityResponse;
import com.zzl.commonbase.exception.BusinessException;
import com.zzl.geo.common.ClientIp;
import com.zzl.geo.common.LocalizedNames;
import com.zzl.geo.mapper.DataVersionMapper;
import com.zzl.geo.model.dto.IpLookupDTO;
import com.zzl.geo.model.entity.CountryDO;
import com.zzl.geo.model.entity.DataVersionDO;
import com.zzl.geo.model.vo.IpLocationVO;
import com.zzl.geo.model.vo.IpLookupBasicVO;
import com.zzl.geo.service.IpGeoService;
import com.zzl.geo.updater.CscUpdater;
import com.zzl.geo.updater.GeoLiteUpdater;
import com.zzl.geo.updater.MmdbRegistry;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import tools.jackson.databind.ObjectMapper;

import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * IP 归属地查询实现。
 * <p>
 * 名称语言策略：mmdb 的 names 与 CSC 的 translations 都是多语言 map，
 * 按 [精确语言 → 语言主干 → 英文] 顺序取值；国家名称优先用 CSC 译文（更完整），mmdb 兜底。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class IpGeoServiceImpl implements IpGeoService {

    private static final String CSC_DATASET = CscUpdater.DATASET;

    private final MmdbRegistry registry;

    private final CountryCache countryCache;

    private final DataVersionMapper dataVersionMapper;

    private final ObjectMapper objectMapper;

    @Override
    public IpLocationVO lookup(IpLookupDTO dto, HttpServletRequest request) {
        IpLocationVO vo = new IpLocationVO();
        ResolvedTarget target = resolveTarget(dto, request);
        vo.setQuery(target.query());
        vo.setIp(target.ip());
        vo.setVersion(target.ip().contains(":") ? "IPv6" : "IPv4");

        if (ClientIp.isReserved(target.address())) {
            vo.setMatched(false);
            vo.setRemark("内网/保留地址，无归属地数据");
            return vo;
        }

        DatabaseReader cityReader = registry.city();
        if (cityReader == null) {
            vo.setMatched(false);
            vo.setRemark("IP 库尚未就绪（启动后首次数据下载中），请稍后重试");
            return vo;
        }

        CityResponse city;
        try {
            city = cityReader.city(target.address());
        } catch (AddressNotFoundException e) {
            vo.setMatched(false);
            vo.setRemark("该 IP 未被 IP 库收录");
            fillAsn(vo::setAsnNumber, vo::setAsnOrganization, target.address());
            fillSources(vo);
            return vo;
        } catch (Exception e) {
            throw new BusinessException("IP 解析失败：" + e.getMessage());
        }
        if (city == null) {
            vo.setMatched(false);
            vo.setRemark("该 IP 未被 IP 库收录");
            fillAsn(vo::setAsnNumber, vo::setAsnOrganization, target.address());
            fillSources(vo);
            return vo;
        }

        vo.setMatched(true);
        fillFromMmdb(vo, city, target.langPrefs());
        fillFromCsc(vo, target.langPrefs());
        fillAsn(vo::setAsnNumber, vo::setAsnOrganization, target.address());
        fillSources(vo);
        return vo;
    }

    @Override
    public IpLookupBasicVO lookupBasic(IpLookupDTO dto, HttpServletRequest request) {
        IpLookupBasicVO vo = new IpLookupBasicVO();
        ResolvedTarget target = resolveTarget(dto, request);
        vo.setQuery(target.query());
        vo.setIp(target.ip());
        vo.setVersion(target.ip().contains(":") ? "IPv6" : "IPv4");

        if (ClientIp.isReserved(target.address())) {
            vo.setMatched(false);
            vo.setRemark("内网/保留地址，无归属地数据");
            return vo;
        }

        DatabaseReader cityReader = registry.city();
        if (cityReader == null) {
            vo.setMatched(false);
            vo.setRemark("IP 库尚未就绪（启动后首次数据下载中），请稍后重试");
            return vo;
        }

        CityResponse city;
        try {
            city = cityReader.city(target.address());
        } catch (AddressNotFoundException e) {
            vo.setMatched(false);
            vo.setRemark("该 IP 未被 IP 库收录");
            fillAsn(vo::setAsnNumber, vo::setAsnOrganization, target.address());
            return vo;
        } catch (Exception e) {
            throw new BusinessException("IP 解析失败：" + e.getMessage());
        }
        if (city == null) {
            vo.setMatched(false);
            vo.setRemark("该 IP 未被 IP 库收录");
            fillAsn(vo::setAsnNumber, vo::setAsnOrganization, target.address());
            return vo;
        }

        vo.setMatched(true);
        fillMmdb(vo, city, target.langPrefs());
        fillAsn(vo::setAsnNumber, vo::setAsnOrganization, target.address());
        fillMmdbSources(vo);
        return vo;
    }

    /** 解析出的查询目标：原始入参、目标 IP、地址对象、语言偏好 */
    private record ResolvedTarget(String query, String ip, InetAddress address, List<String> langPrefs) {}

    /** 域名格式粗校验（字母/数字/点/连字符/下划线，≤253 字符），拦截路径等非法输入；IPv6 字面量在之前已被 isValidIp 接住 */
    private static final java.util.regex.Pattern DOMAIN_PATTERN =
            java.util.regex.Pattern.compile("^(?=.{1,253}$)[A-Za-z0-9_]([A-Za-z0-9._-]{0,250}[A-Za-z0-9])?$");

    /**
     * 确定查询目标：payload 为 IP 字面量时直接使用；为域名时 DNS 解析（A/AAAA）取首个地址；
     * 为空取请求方 IP（X-Forwarded-For/X-Real-IP/remoteAddr）；非法输入/解析失败抛业务异常。
     */
    private ResolvedTarget resolveTarget(IpLookupDTO dto, HttpServletRequest request) {
        String input = dto != null && StringUtils.hasText(dto.getPayload()) ? dto.getPayload().trim() : null;
        String langPrefsInput = dto == null ? null : dto.getLang();
        if (input == null) {
            String clientIp = ClientIp.resolve(request);
            if (!StringUtils.hasText(clientIp)) {
                throw new BusinessException("无法识别目标 IP，请显式传入 payload 参数");
            }
            return new ResolvedTarget(clientIp, clientIp, ClientIp.parseLiteral(clientIp), langPrefs(langPrefsInput));
        }
        if (ClientIp.isValidIp(input)) {
            return new ResolvedTarget(input, input, ClientIp.parseLiteral(input), langPrefs(langPrefsInput));
        }
        if (!DOMAIN_PATTERN.matcher(input).matches()) {
            throw new BusinessException("非法的 IP 或域名：" + input);
        }
        String ip = resolveDomain(input);
        return new ResolvedTarget(input, ip, ClientIp.parseLiteral(ip), langPrefs(langPrefsInput));
    }

    /** 域名 → IP（IDN 兼容；仅 A/AAAA 查询，不触发其他记录类型） */
    private static String resolveDomain(String domain) {
        try {
            String ascii = domain.matches("[\\x00-\\x7F]+") ? domain : java.net.IDN.toASCII(domain);
            InetAddress addr = InetAddress.getByName(ascii);
            return addr.getHostAddress();
        } catch (Exception e) {
            throw new BusinessException("域名解析失败：" + domain);
        }
    }

    // ---------------- mmdb 字段 ----------------

    private void fillFromMmdb(IpLocationVO vo, CityResponse city, List<String> langPrefs) {
        if (city.getContinent() != null) {
            vo.setContinent(city.getContinent().getName());
        }
        if (city.getCountry() != null) {
            vo.setCountryCode(city.getCountry().getIsoCode());
            vo.setCountryName(pickName(city.getCountry().getNames(), langPrefs));
        }
        if (city.getMostSpecificSubdivision() != null) {
            vo.setSubdivisionCode(city.getMostSpecificSubdivision().getIsoCode());
            vo.setSubdivisionName(pickName(city.getMostSpecificSubdivision().getNames(), langPrefs));
        }
        if (city.getCity() != null) {
            vo.setCityName(pickName(city.getCity().getNames(), langPrefs));
        }
        if (city.getPostal() != null) {
            vo.setPostalCode(city.getPostal().getCode());
        }
        if (city.getLocation() != null) {
            vo.setLatitude(city.getLocation().getLatitude());
            vo.setLongitude(city.getLocation().getLongitude());
            vo.setAccuracyRadiusKm(city.getLocation().getAccuracyRadius());
            vo.setTimezone(city.getLocation().getTimeZone());
        }
    }

    /** 纯 mmdb 视图取值，字段口径与 {@link #fillFromMmdb} 一致（目标 VO 不同） */
    private void fillMmdb(IpLookupBasicVO vo, CityResponse city, List<String> langPrefs) {
        if (city.getContinent() != null) {
            vo.setContinent(city.getContinent().getName());
        }
        if (city.getCountry() != null) {
            vo.setCountryCode(city.getCountry().getIsoCode());
            vo.setCountryName(pickName(city.getCountry().getNames(), langPrefs));
        }
        if (city.getMostSpecificSubdivision() != null) {
            vo.setSubdivisionCode(city.getMostSpecificSubdivision().getIsoCode());
            vo.setSubdivisionName(pickName(city.getMostSpecificSubdivision().getNames(), langPrefs));
        }
        if (city.getCity() != null) {
            vo.setCityName(pickName(city.getCity().getNames(), langPrefs));
        }
        if (city.getPostal() != null) {
            vo.setPostalCode(city.getPostal().getCode());
        }
        if (city.getLocation() != null) {
            vo.setLatitude(city.getLocation().getLatitude());
            vo.setLongitude(city.getLocation().getLongitude());
            vo.setAccuracyRadiusKm(city.getLocation().getAccuracyRadius());
            vo.setTimezone(city.getLocation().getTimeZone());
        }
    }

    // ---------------- CSC 增强 ----------------

    private void fillFromCsc(IpLocationVO vo, List<String> langPrefs) {
        CountryDO country = countryCache.byAnyCode(vo.getCountryCode());
        if (country == null) {
            return;
        }
        vo.setCountryCodeIso3(country.getIso3());
        vo.setCountryNative(country.getNativeName());
        vo.setCapital(country.getCapital());
        vo.setPhoneCode(country.getPhonecode());
        vo.setCurrency(country.getCurrency());
        vo.setCurrencyName(country.getCurrencyName());
        vo.setCurrencySymbol(country.getCurrencySymbol());
        vo.setEmoji(country.getEmoji());
        vo.setRegion(country.getRegion());
        vo.setSubregion(country.getSubregion());
        vo.setNationality(country.getNationality());
        vo.setTld(country.getTld());
        if (vo.getTimezone() == null) {
            vo.setTimezone(primaryTimezone(country));
        }
        // CSC 译文优先（覆盖 mmdb 国家名）
        Map<String, String> translations = parseTranslations(country.getTranslations());
        String translated = pickName(translations, langPrefs);
        if (translated != null) {
            vo.setCountryName(translated);
        } else if (vo.getCountryName() == null) {
            vo.setCountryName(country.getName());
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, String> parseTranslations(String json) {
        if (!StringUtils.hasText(json)) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(json, Map.class);
        } catch (Exception e) {
            return Map.of();
        }
    }

    private String primaryTimezone(CountryDO country) {
        if (!StringUtils.hasText(country.getTimezones())) {
            return null;
        }
        try {
            List<Map<String, Object>> zones = objectMapper.readValue(country.getTimezones(), List.class);
            if (!zones.isEmpty()) {
                Object zoneName = zones.get(0).get("zoneName");
                return zoneName != null ? zoneName.toString() : null;
            }
        } catch (Exception e) {
            log.warn("[geo-ip] 国家时区解析失败：{}", e.getMessage());
        }
        return null;
    }

    // ---------------- ASN ----------------

    /** 写入 ASN 字段（GeoLite2-ASN mmdb）；合并视图/纯 mmdb 视图共用，由调用方传 setter */
    private void fillAsn(Consumer<Long> number, Consumer<String> organization, InetAddress address) {
        DatabaseReader asnReader = registry.asn();
        if (asnReader == null) {
            return;
        }
        try {
            AsnResponse asn = asnReader.asn(address);
            number.accept(asn.getAutonomousSystemNumber() == null
                    ? null : asn.getAutonomousSystemNumber().longValue());
            organization.accept(asn.getAutonomousSystemOrganization());
        } catch (Exception e) {
            log.debug("[geo-ip] ASN 查询未命中：{}", e.getMessage());
        }
    }

    private void fillSources(IpLocationVO vo) {
        List<String> sources = new ArrayList<>(3);
        if (registry.cityReady()) {
            sources.add("GeoLite2-City " + registry.getCityVersion());
        }
        if (registry.asnReady()) {
            sources.add("GeoLite2-ASN " + registry.getAsnVersion());
        }
        DataVersionDO csc = dataVersionMapper.selectById(CSC_DATASET);
        if (csc != null) {
            sources.add("countries-states-cities " + csc.getVersion());
        }
        vo.setSources(sources);
    }

    /** 纯 mmdb 版数据来源：只列两个 mmdb 库，不查 CSC 版本表，保持零 DB 查询 */
    private void fillMmdbSources(IpLookupBasicVO vo) {
        List<String> sources = new ArrayList<>(2);
        if (registry.cityReady()) {
            sources.add("GeoLite2-City " + registry.getCityVersion());
        }
        if (registry.asnReady()) {
            sources.add("GeoLite2-ASN " + registry.getAsnVersion());
        }
        vo.setSources(sources);
    }

    // ---------------- 通用工具 ----------------

    /**
     * 语言优先级：精确语言 → 语言主干（zh-CN → zh，zh 补充 zh-CN）→ 英文，见 {@link LocalizedNames}。
     */
    private static List<String> langPrefs(String lang) {
        return LocalizedNames.langPrefs(lang);
    }

    private static String pickName(Map<String, String> names, List<String> prefs) {
        return LocalizedNames.pickName(names, prefs);
    }
}
