package com.zzl.commonbase.utils;

import cn.hutool.crypto.digest.BCrypt;

/**
 * 密码加密工具（基于 Hutool 的 BCrypt 实现）
 *
 * @author Administrator
 * @date 2026/09/14
 */
public class PasswordUtil {

    /**
     * 加密明文密码，每次调用都会生成新的随机盐。
     *
     * @param rawPassword 明文密码
     * @return 密文，形如 $2a$10$xxxxxxxxxxxxxxxxxxxxxx
     */
    public static String encode(String rawPassword) {
        if (rawPassword == null) {
            return null;
        }
        return BCrypt.hashpw(rawPassword, BCrypt.gensalt());
    }

    /**
     * 校验明文密码与密文是否匹配。
     *
     * @param rawPassword     明文密码
     * @param encodedPassword 密文
     * @return 是否匹配
     */
    public static boolean matches(String rawPassword, String encodedPassword) {
        if (rawPassword == null || encodedPassword == null || encodedPassword.isEmpty()) {
            return false;
        }
        return BCrypt.checkpw(rawPassword, encodedPassword);
    }
}
