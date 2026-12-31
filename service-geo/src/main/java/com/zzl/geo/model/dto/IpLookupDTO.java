package com.zzl.geo.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 域名/IP 归属地查询入参。
 */
@Data
@Schema(description = "域名/IP 归属地查询入参")
public class IpLookupDTO {

    @Schema(description = "目标 IP（IPv4/IPv6）或域名（自动 DNS 解析），为空时自动取请求方 IP（优先 X-Forwarded-For/X-Real-IP）", example = "8.8.8.8")
    private String payload;

    @Schema(description = "名称显示语言，如 zh-CN / en，默认 en（带多语言兜底）", example = "zh-CN")
    private String lang;
}
