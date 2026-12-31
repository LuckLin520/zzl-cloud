package com.zzl.geo.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 城市视图。
 */
@Data
@Schema(description = "城市")
public class CityVO {

    @Schema(description = "数据源 ID")
    private Long id;

    @Schema(description = "所属国家 ID")
    private Long countryId;

    @Schema(description = "所属国家 ISO2")
    private String countryCode;

    @Schema(description = "所属国家名称")
    private String countryName;

    @Schema(description = "所属州省 ID")
    private Long stateId;

    @Schema(description = "所属州省代码")
    private String stateCode;

    @Schema(description = "所属州省名称")
    private String stateName;

    @Schema(description = "英文名称")
    private String name;

    @Schema(description = "本地化名称（仅请求 lang 时返回，取 CSC 译文，回退英文名）")
    private String localizedName;

    @Schema(description = "纬度")
    private BigDecimal latitude;

    @Schema(description = "经度")
    private BigDecimal longitude;

    @Schema(description = "IANA 时区")
    private String timezone;
}
