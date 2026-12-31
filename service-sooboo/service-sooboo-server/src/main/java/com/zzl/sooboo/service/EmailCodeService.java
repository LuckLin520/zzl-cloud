package com.zzl.sooboo.service;

/**
 * 邮箱验证码服务：发送与校验。
 *
 * @author Lucklin
 */
public interface EmailCodeService {

    /**
     * 发送邮箱验证码（当前实现仅打印日志，未接入真实邮件发送）。
     *
     * @param email 邮箱
     */
    void sendCode(String email);

    /**
     * 校验邮箱验证码，校验失败抛出 {@code BusinessException}。
     *
     * @param email 邮箱
     * @param code  验证码
     */
    void verify(String email, String code);
}
