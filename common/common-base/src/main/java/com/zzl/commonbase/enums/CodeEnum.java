package com.zzl.commonbase.enums;

import lombok.AllArgsConstructor;

@AllArgsConstructor
public enum CodeEnum {
    SUCCESS(0, "成功"),
    FAIL(1, "失败"),
    DATA_INTEGRITY_VIOLATION(1000, "数据完整性违规"),

    AUTH_ACCOUNT_NOT_FOUND(2000, "账号未注册"),
    AUTH_PWD_FAIL(2001, "密码错误"),
    AUTH_NOT_LOGIN(2002, "未登录"),
    AUTH_LOGIN_EXPIRE(2003, "登录过期"),
    AUTH_ACCOUNT_EXIST(2004, "账号已注册"),
    AUTH_EMAIL_CODE_ERROR(2005, "邮箱验证码错误或已过期"),
    AUTH_EMAIL_CODE_SEND_FREQUENT(2006, "验证码发送过于频繁，请稍后再试"),
    PRO_VERSION_REQUIRED(2007, "非Pro用户"),
    AUTH_NO_PERMISSION(2008, "无权限访问"),

    // 开放平台（API Key 调用方）业务错误码：调用方可按码做程序化处理
    OPEN_API_KEY_MISSING(2100, "缺少 API Key：请通过 X-API-Key 请求头携带（注册后在控制台创建）"),
    OPEN_BALANCE_INSUFFICIENT(2101, "余额不足：当前余额 %s 元，本次调用需 %s 元，请前往控制台联系客服充值"),
    OPEN_API_KEY_INVALID(2102, "API Key 无效"),
    OPEN_API_KEY_DISABLED(2103, "API Key 已被禁用，请前往控制台查看"),
    OPEN_API_KEY_EXPIRED(2104, "API Key 已过期，请前往控制台重新创建"),
    OPEN_ACCOUNT_DISABLED(2105, "账号已被禁用，请联系客服"),

    GATEWAY_TIMEOUT(504, "请求超时"),
    ;

    private Integer code;
    private String msg;

    public Integer getCode() {
        return code;
    }
    public String getMsg() {
        return msg;
    }
}
