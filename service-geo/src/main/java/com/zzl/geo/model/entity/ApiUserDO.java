package com.zzl.geo.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.zzl.commonbase.model.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 开放平台用户（api_user）。登录认证基于 Sa-Token，会话存 redis。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("api_user")
public class ApiUserDO extends BaseDO {

    private String username;

    /** BCrypt 哈希 */
    private String password;

    private String nickname;

    private String email;

    /** USER / ADMIN */
    private String role;

    /** 余额（元） */
    private BigDecimal balance;

    /** 1 启用 0 禁用 */
    private Integer status;
}
