package com.zzl.geo.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.zzl.commonbase.model.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * API 密钥（api_key）。明文仅创建时返回一次，库中只存 SHA-256 哈希。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("api_key")
public class ApiKeyDO extends BaseDO {

    private Long userId;

    private String name;

    /** 密钥前缀（仅用于列表展示，如 zzl-1a2b3c4d） */
    private String keyPrefix;

    /** SHA-256 全文哈希 */
    private String keyHash;

    /** 1 启用 0 禁用 */
    private Integer status;

    private LocalDateTime lastUsedAt;

    /** 过期时间，空为永久 */
    private LocalDateTime expireAt;
}
