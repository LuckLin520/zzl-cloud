package com.zzl.geo.platform.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Schema(description = "API Key（列表项不含明文，明文仅创建时返回一次）")
public class ApiKeyVO {

    private Long id;

    @Schema(description = "所属用户 ID")
    private Long userId;

    @Schema(description = "所属用户名")
    private String username;

    private String name;

    @Schema(description = "密钥前缀（用于识别）", example = "zzl-1a2b3c4d")
    private String keyPrefix;

    private Integer status;

    private LocalDateTime lastUsedAt;

    private LocalDateTime expireAt;

    private LocalDateTime createTime;

    public static ApiKeyVO of(com.zzl.geo.model.entity.ApiKeyDO k) {
        ApiKeyVO vo = new ApiKeyVO();
        vo.setId(k.getId());
        vo.setUserId(k.getUserId());
        vo.setName(k.getName());
        vo.setKeyPrefix(k.getKeyPrefix());
        vo.setStatus(k.getStatus());
        vo.setLastUsedAt(k.getLastUsedAt());
        vo.setExpireAt(k.getExpireAt());
        vo.setCreateTime(k.getCreateTime());
        return vo;
    }
}
