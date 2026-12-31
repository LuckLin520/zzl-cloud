package com.zzl.sooboo.model.dto;

import com.zzl.sooboo.model.enums.SyncTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/**
 * 用户同步数据请求。
 *
 * @author Lucklin
 */
public record UserSyncDTO(
        @NotNull
        @Schema(description = "同步类型")
        SyncTypeEnum type,
        @Schema(description = "同步内容")
        String content
) {
}
