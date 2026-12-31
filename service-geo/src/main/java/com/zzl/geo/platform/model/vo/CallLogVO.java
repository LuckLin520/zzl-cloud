package com.zzl.geo.platform.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Schema(description = "API 调用日志")
public class CallLogVO {

    private Long id;

    private Long keyId;

    @Schema(description = "API Key 名称")
    private String keyName;

    private String productCode;

    private String method;

    private String path;

    private String clientIp;

    private Integer success;

    @Schema(description = "本次扣费（元）")
    private BigDecimal cost;

    private Integer latencyMs;

    private LocalDateTime createTime;
}
