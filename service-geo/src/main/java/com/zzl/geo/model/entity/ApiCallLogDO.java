package com.zzl.geo.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.zzl.commonbase.model.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * API 调用计费日志（api_call_log）：每次开放 API 调用一行，成功调用记录扣费。
 * <p>
 * 高频写入，id 用数据库自增（非雪花），减小索引长度。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("api_call_log")
public class ApiCallLogDO extends BaseDO {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long keyId;

    /** 命中的计费商品编码（未定价接口为空） */
    private String productCode;

    private String method;

    private String path;

    private String clientIp;

    private Integer success;

    /** 本次扣费（元） */
    private BigDecimal cost;

    private Integer latencyMs;
}
