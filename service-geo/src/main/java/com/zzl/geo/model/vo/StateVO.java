package com.zzl.geo.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 州省视图（树查询时携带 cities）。
 */
@Data
@Schema(description = "州省")
public class StateVO {

    @Schema(description = "数据源 ID")
    private Long id;

    @Schema(description = "所属国家 ID")
    private Long countryId;

    @Schema(description = "所属国家 ISO2")
    private String countryCode;

    @Schema(description = "所属国家名称")
    private String countryName;

    @Schema(description = "英文名称")
    private String name;

    @Schema(description = "本地化名称（仅请求 lang 时返回，取 CSC 译文，回退英文名）")
    private String localizedName;

    @Schema(description = "州省代码")
    private String stateCode;

    @Schema(description = "ISO 3166-2 全码")
    private String iso31662;

    @Schema(description = "本地语名称")
    private String nativeName;

    @Schema(description = "行政类型")
    private String type;

    @Schema(description = "纬度")
    private BigDecimal latitude;

    @Schema(description = "经度")
    private BigDecimal longitude;

    @Schema(description = "IANA 时区")
    private String timezone;

    @Schema(description = "下辖城市（仅树查询 withCities=true 时返回）")
    private List<CityVO> cities;
}
