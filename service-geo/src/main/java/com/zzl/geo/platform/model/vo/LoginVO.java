package com.zzl.geo.platform.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
@Schema(description = "登录结果：token 需在后续请求 header 中携带（satoken: <token>）")
public class LoginVO {

    @Schema(description = "Sa-Token 会话令牌，后续请求以 header `satoken` 携带")
    private String token;

    private UserVO user;
}
