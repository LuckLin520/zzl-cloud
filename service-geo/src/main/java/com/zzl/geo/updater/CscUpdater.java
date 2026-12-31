package com.zzl.geo.updater;

import com.zzl.geo.config.GeoProperties;
import com.zzl.geo.mapper.CityMapper;
import com.zzl.geo.mapper.CountryMapper;
import com.zzl.geo.mapper.DataVersionMapper;
import com.zzl.geo.mapper.GeoStageMapper;
import com.zzl.geo.mapper.StateMapper;
import com.zzl.geo.mapper.TranslationMapper;
import com.zzl.geo.model.entity.CityDO;
import com.zzl.geo.model.entity.CountryDO;
import com.zzl.geo.model.entity.DataVersionDO;
import com.zzl.geo.model.entity.StateDO;
import com.zzl.geo.model.entity.TranslationDO;
import com.zzl.geo.service.impl.CountryCache;
import cn.hutool.core.text.csv.CsvParser;
import cn.hutool.core.text.csv.CsvReadConfig;
import cn.hutool.core.text.csv.CsvRow;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;

/**
 * 全球行政区划数据源更新器（数据源：dr5hn/countries-states-cities-database，ODbL-1.0）。
 * <p>
 * 该仓库的 Release 资产 {@code json-countries+states+cities.json.gz} 为分层结构
 * （country.states[].cities[]，250 国 / 5300+ 州省 / 15 万+ 城市，解压约 46MB），导入时反规范化出
 * 国家/州省冗余列；配套资产 {@code csv-translations.csv.gz}（约 290 万行，place_id 与各表 id 对齐）
 * 提供五级 × 约 19 种语言的多语言名称，聚合进三张主表的 translations JSON 列（国家级沿用合并
 * JSON 自带的 translations，同源同值）。
 * <p>
 * 优雅换版（影子表方案）：流式写入 {@code *_stage} 影子表（全程不锁主表、不影响在线查询）→
 * 全部成功后用单条 {@code RENAME TABLE} 原子换名（旧主表轮回成为下一轮影子表）；
 * 任一步失败只需清空影子表，主表数据原封不动。城市数据不走大事务，无长 undo。
 * 翻译导入失败同样放弃本轮（避免用 translations 全空的新表覆盖线上已有翻译）；
 * 仅首次导入（主表尚无数据）允许无翻译降级上线。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CscUpdater {

    public static final String DATASET = "csc";

    private static final String REPO_OWNER = "dr5hn";

    private static final String REPO_NAME = "countries-states-cities-database";

    private static final String ASSET = "json-countries+states+cities.json.gz";

    /** 多语言名称资产（place_id,place_type,language,translation 五级翻译，与主资产同一 Release） */
    private static final String ASSET_TRANSLATIONS = "csv-translations.csv.gz";

    private static final String TABLE_COUNTRY_STAGE = "geo_country_stage";

    private static final String TABLE_STATE_STAGE = "geo_state_stage";

    private static final String TABLE_CITY_STAGE = "geo_city_stage";

    /** 多值批量插入的批大小（500 行 × 13 列，远低于 MySQL 占位符上限） */
    private static final int BATCH_SIZE = 500;

    /** 翻译批量插入的批大小（2000 行 × 4 列） */
    private static final int TRANSLATION_BATCH_SIZE = 2000;

    /** 导入重试次数与基础退避 */
    private static final int IMPORT_ATTEMPTS = 3;

    private static final long RETRY_BACKOFF_SECONDS = 5;

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final GitHubReleaseClient releaseClient;

    private final GeoProperties properties;

    private final UpdateTrace trace;

    private final GeoStageMapper stageMapper;

    private final TranslationMapper translationMapper;

    private final CountryMapper countryMapper;

    private final StateMapper stateMapper;

    private final CityMapper cityMapper;

    private final DataVersionMapper dataVersionMapper;

    private final CountryCache countryCache;

    /**
     * 检查并按需更新：远端 tag 与本地版本一致且表内有数据则跳过，否则整包导入。
     */
    public UpdateOutcome refresh(String trigger) {
        long start = System.currentTimeMillis();
        GeoProperties.Update update = properties.getUpdate();
        if (!update.isEnabled() || !update.getCsc().isEnabled()) {
            return UpdateOutcome.disabled(DATASET, start);
        }
        trace.checking(DATASET);
        GitHubReleaseClient.Release release = releaseClient.latest(REPO_OWNER, REPO_NAME);
        if (release == null || release.tagName() == null) {
            String reason = "查询 GitHub 最新 Release 失败，沿用本地数据";
            trace.fail(DATASET, reason);
            return UpdateOutcome.failed(DATASET, reason, start);
        }
        String tag = release.tagName();
        DataVersionDO current = dataVersionMapper.selectById(DATASET);
        String localVersion = current == null ? null : current.getVersion();
        if (tag.equals(localVersion) && cityMapper.hasAny()) {
            trace.ok(DATASET, "行政区划已是最新：" + tag);
            return UpdateOutcome.upToDate(DATASET, "无更新（" + tag + "）", start);
        }
        String assetUrl = release.assetUrl(ASSET);
        if (assetUrl == null) {
            String reason = "Release " + tag + " 缺少资产 " + ASSET;
            trace.fail(DATASET, reason);
            return UpdateOutcome.failed(DATASET, reason, start);
        }
        // 翻译资产缺失同样视为本轮失败（applyTranslations 抛异常），避免无翻译覆盖线上数据
        String translationUrl = release.assetUrl(ASSET_TRANSLATIONS);
        log.info("[geo-csc] 发现新版本 {}（本地 {}），开始导入", tag, localVersion);
        try {
            String detail = null;
            Exception last = null;
            // 下载/导入整体幂等（每轮从影子表 TRUNCATE 开始），网络抖动时有界重试
            for (int attempt = 1; attempt <= IMPORT_ATTEMPTS && detail == null; attempt++) {
                try {
                    detail = importAndSwap(assetUrl, translationUrl, tag);
                } catch (Exception e) {
                    last = e;
                    if (attempt < IMPORT_ATTEMPTS) {
                        log.warn("[geo-csc] 第 {}/{} 次导入失败：{}，{}s 后重试", attempt, IMPORT_ATTEMPTS,
                                e.getMessage(), RETRY_BACKOFF_SECONDS * attempt);
                        Thread.sleep(RETRY_BACKOFF_SECONDS * attempt * 1000);
                    }
                }
            }
            if (detail == null) {
                throw last;
            }
            countryCache.reload();
            upsertVersion(DATASET, tag, detail);
            String change = localVersion == null ? "首次导入 " + tag : localVersion + " -> " + tag;
            trace.ok(DATASET, "行政区划已更新：" + change + "（" + detail + "）");
            log.info("[geo-csc] 导入完成：{}（{}）", tag, detail);
            return UpdateOutcome.updated(DATASET, change + "，" + detail, start);
        } catch (Exception e) {
            cleanStages();
            log.error("[geo-csc] 导入失败，本地数据（{}）不受影响", localVersion, e);
            trace.fail(DATASET, "导入失败：" + e.getMessage());
            return UpdateOutcome.failed(DATASET, e.getMessage(), start);
        }
    }

    /** 按数据集主键 upsert 版本标记（先查后写，规避 jsqlparser 兼容性问题） */
    private void upsertVersion(String dataset, String version, String detail) {
        DataVersionDO existing = dataVersionMapper.selectById(dataset);
        if (existing == null) {
            DataVersionDO row = new DataVersionDO();
            row.setDataset(dataset);
            row.setVersion(version);
            row.setDetail(detail);
            row.setUpdateTime(java.time.LocalDateTime.now());
            dataVersionMapper.insert(row);
        } else {
            existing.setVersion(version);
            existing.setDetail(detail);
            existing.setUpdateTime(java.time.LocalDateTime.now());
            dataVersionMapper.updateById(existing);
        }
    }

    /** 下载 → 流式解析写入影子表 → 翻译聚合 → 原子换名，返回版本明细 */
    private String importAndSwap(String assetUrl, String translationUrl, String tag) throws Exception {
        stageMapper.ensureCountryStage();
        stageMapper.ensureStateStage();
        stageMapper.ensureCityStage();
        stageMapper.truncateCountryStage();
        stageMapper.truncateStateStage();
        stageMapper.truncateCityStage();

        long countries;
        long states;
        long cities;
        try (DownloadedStream stream = new DownloadedStream(releaseClient, assetUrl)) {
            try (JsonParser parser = JSON.createParser(stream.gzip())) {
                long[] counts = importStream(parser);
                countries = counts[0];
                states = counts[1];
                cities = counts[2];
            }
        }
        if (countries == 0 || cities == 0) {
            throw new IllegalStateException("解析结果为空（countries=" + countries + ", cities=" + cities + "），疑似数据文件异常");
        }
        TranslationStats tr = null;
        try {
            tr = applyTranslations(translationUrl, tag);
        } catch (Exception e) {
            if (cityMapper.hasAny()) {
                // 线上已有数据：放弃本轮换版，保护已有 translations 不被全空覆盖；
                // 版本号不推进，下轮触发自动重试
                throw new IllegalStateException("多语言翻译导入失败，放弃本轮换版以保护线上数据：" + e.getMessage(), e);
            }
            // 首次导入（主表尚无数据）：允许无翻译降级上线，空表更糟
            log.warn("[geo-csc] 翻译导入失败，但主表尚无数据，降级上线无翻译版本：{}", e.getMessage());
        }
        // 三张表各自单条 RENAME 原子换名；查询只单表访问，无跨表一致性窗口
        stageMapper.swapCountry();
        stageMapper.swapState();
        stageMapper.swapCity();
        return "countries=%d,states=%d,cities=%d".formatted(countries, states, cities)
                + (tr != null
                        ? ",translations=%d,stateFilled=%d,cityFilled=%d".formatted(tr.csvRows(), tr.stateFilled(), tr.cityFilled())
                        : ",translations=skipped");
    }

    /** 翻译导入结果：CSV 行数 + 实际聚合到州/城影子表的行数（detail 可观测缺口） */
    private record TranslationStats(long csvRows, int stateFilled, int cityFilled) {
    }

    /**
     * 导入并聚合多语言翻译（place_type 取 state/city；country 沿用合并 JSON 自带的 translations，同源同值）。
     * 成功返回 CSV 行数与实际聚合行数；资产缺失/下载解析/聚合任一失败直接抛异常，
     * 由调用方决定放弃本轮（保护线上 translations）还是降级上线（仅首次导入）。
     */
    private TranslationStats applyTranslations(String url, String tag) throws Exception {
        if (url == null) {
            throw new IllegalStateException("Release " + tag + " 缺少资产 " + ASSET_TRANSLATIONS);
        }
        try {
            stageMapper.ensureTranslationStage();
            stageMapper.truncateTranslationStage();
            long rows = importTranslations(url);
            int states = stageMapper.fillStateTranslations();
            int cities = stageMapper.fillCityTranslations();
            return new TranslationStats(rows, states, cities);
        } finally {
            try {
                stageMapper.truncateTranslationStage();
            } catch (Exception e) {
                log.warn("[geo-csc] 翻译临时表清理失败（下轮导入前会再次 TRUNCATE）：{}", e.getMessage());
            }
        }
    }

    /** 流式解析翻译 CSV → 批量写入影子表，返回导入行数（首行表头自动跳过） */
    private long importTranslations(String url) throws Exception {
        long rows = 0;
        List<TranslationDO> batch = new ArrayList<>(TRANSLATION_BATCH_SIZE);
        try (DownloadedStream stream = new DownloadedStream(releaseClient, url);
             CsvParser parser = new CsvParser(new InputStreamReader(stream.gzip(), StandardCharsets.UTF_8),
                     CsvReadConfig.defaultConfig())) {
            boolean headerChecked = false;
            while (parser.hasNext()) {
                List<String> raw = parser.next().getRawList();
                if (!headerChecked) {
                    headerChecked = true;
                    if (!raw.isEmpty() && "place_id".equals(raw.get(0).trim())) {
                        continue;
                    }
                }
                if (raw.size() < 4) {
                    continue;
                }
                TranslationDO t = new TranslationDO();
                try {
                    t.setPlaceId(Long.parseLong(raw.get(0).trim()));
                } catch (NumberFormatException e) {
                    continue;
                }
                t.setPlaceType(raw.get(1).trim());
                t.setLanguage(raw.get(2).trim());
                t.setTranslation(raw.get(3));
                batch.add(t);
                if (batch.size() >= TRANSLATION_BATCH_SIZE) {
                    translationMapper.batchInsertStage(batch);
                    rows += batch.size();
                    batch.clear();
                }
            }
        }
        if (!batch.isEmpty()) {
            translationMapper.batchInsertStage(batch);
            rows += batch.size();
        }
        return rows;
    }

    /**
     * 流式分层解析：逐国家 readValueAsTree（单个国家的子树常驻内存，峰值仅数 MB），边解析边批量入库。
     */
    private long[] importStream(JsonParser parser) throws java.io.IOException {
        List<CountryDO> countryBatch = new ArrayList<>(BATCH_SIZE);
        List<StateDO> stateBatch = new ArrayList<>(BATCH_SIZE);
        List<CityDO> cityBatch = new ArrayList<>(BATCH_SIZE);
        long countries = 0;
        long states = 0;
        long cities = 0;

        if (parser.nextToken() != JsonToken.START_ARRAY) {
            throw new IllegalStateException("数据文件顶层不是 JSON 数组");
        }
        while (parser.nextToken() == JsonToken.START_OBJECT) {
            ObjectNode countryNode = (ObjectNode) parser.readValueAsTree();
            CountryDO country = buildCountry(countryNode);
            countryBatch.add(country);
            if (countryBatch.size() >= BATCH_SIZE) {
                countryMapper.batchInsert(TABLE_COUNTRY_STAGE, countryBatch);
                countryBatch.clear();
            }
            countries++;

            long countryId = country.getId();
            String countryCode = country.getIso2();
            String countryName = country.getName();
            ArrayNode stateNodes = (ArrayNode) countryNode.get("states");
            if (stateNodes == null) {
                continue;
            }
            for (JsonNode sn : stateNodes) {
                ObjectNode stateNode = (ObjectNode) sn;
                StateDO state = buildState(stateNode, countryId, countryCode, countryName);
                stateBatch.add(state);
                if (stateBatch.size() >= BATCH_SIZE) {
                    stateMapper.batchInsert(TABLE_STATE_STAGE, stateBatch);
                    stateBatch.clear();
                }
                states++;

                long stateId = state.getId();
                String stateCode = state.getStateCode();
                String stateName = state.getName();
                ArrayNode cityNodes = (ArrayNode) stateNode.get("cities");
                if (cityNodes == null) {
                    continue;
                }
                for (JsonNode cn : cityNodes) {
                    CityDO city = buildCity((ObjectNode) cn, countryId, countryCode, countryName,
                            stateId, stateCode, stateName);
                    cityBatch.add(city);
                    if (cityBatch.size() >= BATCH_SIZE) {
                        cityMapper.batchInsert(TABLE_CITY_STAGE, cityBatch);
                        cityBatch.clear();
                    }
                    cities++;
                }
            }
        }
        if (!countryBatch.isEmpty()) {
            countryMapper.batchInsert(TABLE_COUNTRY_STAGE, countryBatch);
        }
        if (!stateBatch.isEmpty()) {
            stateMapper.batchInsert(TABLE_STATE_STAGE, stateBatch);
        }
        if (!cityBatch.isEmpty()) {
            cityMapper.batchInsert(TABLE_CITY_STAGE, cityBatch);
        }
        return new long[]{countries, states, cities};
    }

    private CountryDO buildCountry(ObjectNode node) {
        CountryDO c = new CountryDO();
        c.setId(node.get("id").asLong());
        c.setName(text(node, "name"));
        c.setIso2(text(node, "iso2"));
        c.setIso3(text(node, "iso3"));
        c.setNumericCode(text(node, "numeric_code"));
        c.setPhonecode(text(node, "phonecode"));
        c.setCapital(text(node, "capital"));
        c.setCurrency(text(node, "currency"));
        c.setCurrencyName(text(node, "currency_name"));
        c.setCurrencySymbol(text(node, "currency_symbol"));
        c.setTld(text(node, "tld"));
        c.setNativeName(text(node, "native"));
        c.setRegion(text(node, "region"));
        c.setSubregion(text(node, "subregion"));
        c.setNationality(text(node, "nationality"));
        JsonNode population = node.get("population");
        c.setPopulation(population == null || population.isNull() ? null : population.asLong());
        JsonNode gdp = node.get("gdp");
        c.setGdp(gdp == null || gdp.isNull() ? null : gdp.asLong());
        c.setLatitude(decimal(node, "latitude"));
        c.setLongitude(decimal(node, "longitude"));
        c.setEmoji(text(node, "emoji"));
        c.setEmojiU(text(node, "emojiU"));
        JsonNode timezones = node.get("timezones");
        c.setTimezones(timezones == null || timezones.isNull() ? "[]" : timezones.toString());
        JsonNode translations = node.get("translations");
        c.setTranslations(translations == null || translations.isNull() ? "{}" : translations.toString());
        return c;
    }

    private StateDO buildState(ObjectNode node, long countryId, String countryCode, String countryName) {
        StateDO s = new StateDO();
        s.setId(node.get("id").asLong());
        s.setCountryId(countryId);
        s.setCountryCode(countryCode);
        s.setCountryName(countryName);
        s.setName(text(node, "name"));
        // 数据源州省代码字段名为 iso2
        s.setStateCode(text(node, "iso2"));
        s.setIso31662(text(node, "iso3166_2"));
        s.setNativeName(text(node, "native"));
        s.setType(text(node, "type"));
        s.setLatitude(decimal(node, "latitude"));
        s.setLongitude(decimal(node, "longitude"));
        s.setTimezone(text(node, "timezone"));
        return s;
    }

    private CityDO buildCity(ObjectNode node, long countryId, String countryCode, String countryName,
                             long stateId, String stateCode, String stateName) {
        CityDO c = new CityDO();
        c.setId(node.get("id").asLong());
        c.setCountryId(countryId);
        c.setCountryCode(countryCode);
        c.setCountryName(countryName);
        c.setStateId(stateId);
        c.setStateCode(stateCode);
        c.setStateName(stateName);
        c.setName(text(node, "name"));
        c.setLatitude(decimal(node, "latitude"));
        c.setLongitude(decimal(node, "longitude"));
        c.setTimezone(text(node, "timezone"));
        return c;
    }

    private static String text(ObjectNode node, String field) {
        JsonNode v = node.get(field);
        return v == null || v.isNull() ? null : v.asText();
    }

    private static BigDecimal decimal(ObjectNode node, String field) {
        JsonNode v = node.get(field);
        if (v == null || v.isNull() || v.asText().isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(v.asText());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void cleanStages() {
        try {
            stageMapper.truncateCountryStage();
            stageMapper.truncateStateStage();
            stageMapper.truncateCityStage();
            stageMapper.truncateTranslationStage();
        } catch (Exception e) {
            log.warn("[geo-csc] 影子表清理失败（不影响线上数据，下轮导入前会再次 TRUNCATE）：{}", e.getMessage());
        }
    }

    /** 下载流持有器：保持 HTTP 响应流开启直到导入结束 */
    private static final class DownloadedStream implements AutoCloseable {

        private final InputStream http;

        DownloadedStream(GitHubReleaseClient client, String url) throws Exception {
            this.http = client.openStream(url);
        }

        InputStream gzip() throws java.io.IOException {
            return new GZIPInputStream(http, 8192);
        }

        @Override
        public void close() throws java.io.IOException {
            http.close();
        }
    }
}
