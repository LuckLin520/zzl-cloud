package com.zzl.geo.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.zzl.commonbase.model.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 国家（数据源 dr5hn/countries-states-cities-database）。
 * <p>
 * id 为数据源自带 ID，导入时显式写入，保证多次导入间稳定；
 * timezones/translations 保留数据源原始 JSON。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("geo_country")
public class CountryDO extends BaseDO {

    /** 数据源自带 ID，不走雪花 */
    @TableId(type = IdType.INPUT)
    private Long id;

    private String name;

    private String iso2;

    private String iso3;

    private String numericCode;

    private String phonecode;

    private String capital;

    private String currency;

    private String currencyName;

    private String currencySymbol;

    private String tld;

    /** 数据源 native 列（native 为 Java 保留字，属性名避开） */
    @TableField("native")
    private String nativeName;

    private String region;

    private String subregion;

    private String nationality;

    private Long population;

    private Long gdp;

    private BigDecimal latitude;

    private BigDecimal longitude;

    private String emoji;

    private String emojiU;

    /** 时区列表，原始 JSON 字符串 */
    private String timezones;

    /** 多语言名称，原始 JSON 字符串 */
    private String translations;
}
