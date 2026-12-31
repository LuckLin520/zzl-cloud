package com.zzl.geo.model.entity;

import lombok.Data;

/**
 * 数据源翻译行（Release 资产 csv-translations.csv.gz 的 CSV 行，临时影子表 geo_translation_stage）。
 * <p>
 * 覆盖 country/state/city/region/subregion 五级 × 约 19 种语言，place_id 与各级行政区划表 id 对齐；
 * 仅作为导入中间产物，按 place_type 聚合进主表 translations 列后即清空，不常驻。
 */
@Data
public class TranslationDO {

    private Long placeId;

    private String placeType;

    private String language;

    private String translation;
}
