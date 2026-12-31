package com.zzl.geo.platform.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 创建结果：比列表项多一个明文字段，服务端不保存明文、此接口每次仅返回这一次 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "创建 API Key 结果（key 为明文，仅此一次展示，请妥善保存）")
public class ApiKeyCreatedVO extends ApiKeyVO {

    @Schema(description = "API Key 明文（仅创建时返回一次）", example = "zzl-9f8e7d6c5b4a3f2e1d0c...")
    private String key;
}
