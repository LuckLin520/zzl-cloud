package com.zzl.sooboo.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.zzl.commonbase.model.BaseDO;
import com.zzl.sooboo.model.enums.SyncTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 用户同步数据实体。
 *
 * @author Lucklin
 */
@Data
@TableName("user_sync")
public class UserSyncDO extends BaseDO {

    @Schema(description = "用户id")
    private Long userId;

    @Schema(description = "同步类型")
    private SyncTypeEnum type;

    @Schema(description = "同步内容")
    private String content;
}
