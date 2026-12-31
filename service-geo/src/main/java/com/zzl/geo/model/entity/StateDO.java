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
 * 州/省（数据源 dr5hn/countries-states-cities-database）。
 * <p>
 * 数据源字段 iso2 即州省代码，映射为 stateCode；国家信息为导入时反规范的冗余列。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("geo_state")
public class StateDO extends BaseDO {

    /** 数据源自带 ID，不走雪花 */
    @TableId(type = IdType.INPUT)
    private Long id;

    private Long countryId;

    private String countryCode;

    private String countryName;

    private String name;

    private String stateCode;

    /** 数据源 iso3166_2 列（驼峰转下划线不处理数字，需显式指定列名） */
    @TableField("iso3166_2")
    private String iso31662;

    /** 数据源 native 列 */
    @TableField("native")
    private String nativeName;

    private String type;

    private BigDecimal latitude;

    private BigDecimal longitude;

    private String timezone;

    /** 多语言名称，原始 JSON 字符串（数据源 csv-translations 资产） */
    private String translations;
}
