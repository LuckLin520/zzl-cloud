package com.zzl.sooboo.service;

/**
 * fences_user 专用邮箱验证码服务：发送与校验（与主 user 隔离）。
 */
public interface FencesEmailCodeService {

    void sendCode(String email);

    void verify(String email, String code);
}
