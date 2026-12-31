package com.zzl.geo.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 国家视图。
 */
@Data
@Schema(description = "国家")
public class CountryVO {

    @Schema(description = "数据源 ID")
    private Long id;

    @Schema(description = "英文名称")
    private String name;

    @Schema(description = "本地化名称（仅请求 lang 时返回，取 CSC 译文，回退英文名）")
    private String localizedName;

    @Schema(description = "ISO2 编码")
    private String iso2;

    @Schema(description = "ISO3 编码")
    private String iso3;

    @Schema(description = "ISO 数字码")
    private String numericCode;

    @Schema(description = "国际电话区号")
    private String phonecode;

    @Schema(description = "首都")
    private String capital;

    @Schema(description = "货币代码")
    private String currency;

    @Schema(description = "货币名称")
    private String currencyName;

    @Schema(description = "货币符号")
    private String currencySymbol;

    @Schema(description = "顶级域名")
    private String tld;

    @Schema(description = "本地语名称")
    private String nativeName;

    @Schema(description = "大洲")
    private String region;

    @Schema(description = "子区域")
    private String subregion;

    @Schema(description = "国籍称谓")
    private String nationality;

    @Schema(description = "人口")
    private Long population;

    @Schema(description = "GDP（美元）")
    private Long gdp;

    @Schema(description = "纬度")
    private BigDecimal latitude;

    @Schema(description = "经度")
    private BigDecimal longitude;

    @Schema(description = "国旗 emoji")
    private String emoji;

    @Schema(description = "时区列表（仅详情接口返回）")
    private List<Map<String, Object>> timezones;

    @Schema(description = "多语言名称（仅详情接口返回）")
    private Map<String, String> translations;
}
