package com.zzl.geo.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.zzl.commonbase.model.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 城市（数据源 dr5hn/countries-states-cities-database，导出为分层嵌套，导入时反规范化）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("geo_city")
public class CityDO extends BaseDO {

    /** 数据源自带 ID，不走雪花 */
    @TableId(type = IdType.INPUT)
    private Long id;

    private Long countryId;

    private String countryCode;

    private String countryName;

    private Long stateId;

    private String stateCode;

    private String stateName;

    private String name;

    private BigDecimal latitude;

    private BigDecimal longitude;

    private String timezone;

    /** 多语言名称，原始 JSON 字符串（数据源 csv-translations 资产） */
    private String translations;
}
