package com.zzl.geo.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * IP 归属地查询结果（含行政区划增强信息）。
 */
@Data
@Schema(description = "IP 归属地查询结果")
public class IpLocationVO {

    @Schema(description = "查询入参（IP 或域名；入参为域名时即原样返回域名）")
    private String query;

    @Schema(description = "实际查询的 IP（入参为域名时为解析结果）")
    private String ip;

    @Schema(description = "IP 协议版本：IPv4 / IPv6")
    private String version;

    @Schema(description = "是否在 IP 库中命中（内网/保留地址/未收录为 false）")
    private Boolean matched;

    @Schema(description = "未命中原因说明")
    private String remark;

    @Schema(description = "大洲（英文）")
    private String continent;

    @Schema(description = "国家 ISO2 编码", example = "US")
    private String countryCode;

    @Schema(description = "国家 ISO3 编码", example = "USA")
    private String countryCodeIso3;

    @Schema(description = "国家名称（目标语言，缺失时回退英文）")
    private String countryName;

    @Schema(description = "国家本地语名称")
    private String countryNative;

    @Schema(description = "首都")
    private String capital;

    @Schema(description = "国际电话区号", example = "1")
    private String phoneCode;

    @Schema(description = "货币代码", example = "USD")
    private String currency;

    @Schema(description = "货币名称")
    private String currencyName;

    @Schema(description = "货币符号", example = "$")
    private String currencySymbol;

    @Schema(description = "国旗 emoji", example = "🇺🇸")
    private String emoji;

    @Schema(description = "大洲/地区（如 Asia）")
    private String region;

    @Schema(description = "子区域（如 Southern Asia）")
    private String subregion;

    @Schema(description = "国籍称谓（如 American）")
    private String nationality;

    @Schema(description = "国家顶级域名（如 .us）")
    private String tld;

    @Schema(description = "省州 ISO 代码（如 CA）")
    private String subdivisionCode;

    @Schema(description = "省州名称（目标语言）")
    private String subdivisionName;

    @Schema(description = "城市名称（目标语言）")
    private String cityName;

    @Schema(description = "邮编")
    private String postalCode;

    @Schema(description = "纬度")
    private Double latitude;

    @Schema(description = "经度")
    private Double longitude;

    @Schema(description = "定位精度半径（公里）")
    private Integer accuracyRadiusKm;

    @Schema(description = "IANA 时区（如 America/Los_Angeles）")
    private String timezone;

    @Schema(description = "ASN 自治系统号")
    private Long asnNumber;

    @Schema(description = "ASN 组织/运营商")
    private String asnOrganization;

    @Schema(description = "命中的数据来源及版本")
    private List<String> sources;
}
