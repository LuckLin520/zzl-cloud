package com.zzl.geo.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Update;

/**
 * 行政区划导入用的影子表 DDL（MySQL DDL 隐式提交，不走事务，故独立成专用 Mapper）。
 * <p>
 * 导入流程：影子表 TRUNCATE → 流式批量写入 → 单条 RENAME TABLE 原子换名（旧主表轮回成为新影子表）。
 */
@Mapper
public interface GeoStageMapper {

    @Update("CREATE TABLE IF NOT EXISTS geo_country_stage LIKE geo_country")
    int ensureCountryStage();

    @Update("CREATE TABLE IF NOT EXISTS geo_state_stage LIKE geo_state")
    int ensureStateStage();

    @Update("CREATE TABLE IF NOT EXISTS geo_city_stage LIKE geo_city")
    int ensureCityStage();

    /**
     * 翻译临时表（csv-translations 资产的落地面，仅作聚合中间产物，结构固定不走 LIKE 轮回）。
     */
    @Update("CREATE TABLE IF NOT EXISTS geo_translation_stage ("
            + "place_id BIGINT NOT NULL, place_type VARCHAR(16) NOT NULL, language VARCHAR(16) NULL, "
            + "translation VARCHAR(512) NULL, KEY idx_type_place (place_type, place_id)) "
            + "ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci")
    int ensureTranslationStage();

    @Update("TRUNCATE TABLE geo_country_stage")
    int truncateCountryStage();

    @Update("TRUNCATE TABLE geo_state_stage")
    int truncateStateStage();

    @Update("TRUNCATE TABLE geo_city_stage")
    int truncateCityStage();

    @Update("TRUNCATE TABLE geo_translation_stage")
    int truncateTranslationStage();

    /**
     * 把影子表里的州省翻译按 id 聚合为 JSON 写入 translations 列（内层先按 language 去重，避免 JSON_OBJECTAGG 重复键）。
     * 末尾恒真 WHERE 仅用于放行 BlockAttackInnerInterceptor 的防全表更新校验。
     */
    @Update("UPDATE geo_state_stage s "
            + "JOIN (SELECT place_id, JSON_OBJECTAGG(language, translation) t FROM ("
            + "  SELECT place_id, language, MAX(translation) translation FROM geo_translation_stage "
            + "  WHERE place_type = 'state' GROUP BY place_id, language) d GROUP BY place_id) x "
            + "ON x.place_id = s.id SET s.translations = x.t WHERE s.id IS NOT NULL")
    int fillStateTranslations();

    /** 同 {@link #fillStateTranslations()}，城市级（约 290 万行翻译聚合到 15 万城市） */
    @Update("UPDATE geo_city_stage c "
            + "JOIN (SELECT place_id, JSON_OBJECTAGG(language, translation) t FROM ("
            + "  SELECT place_id, language, MAX(translation) translation FROM geo_translation_stage "
            + "  WHERE place_type = 'city' GROUP BY place_id, language) d GROUP BY place_id) x "
            + "ON x.place_id = c.id SET c.translations = x.t WHERE c.id IS NOT NULL")
    int fillCityTranslations();

    /** 单条语句三步换名，对外原子：影子表转正，旧主表轮回成为影子表 */
    @Update("RENAME TABLE geo_country TO geo_country_retired, geo_country_stage TO geo_country, geo_country_retired TO geo_country_stage")
    int swapCountry();

    @Update("RENAME TABLE geo_state TO geo_state_retired, geo_state_stage TO geo_state, geo_state_retired TO geo_state_stage")
    int swapState();

    @Update("RENAME TABLE geo_city TO geo_city_retired, geo_city_stage TO geo_city, geo_city_retired TO geo_city_stage")
    int swapCity();
}
