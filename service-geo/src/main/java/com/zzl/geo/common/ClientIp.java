package com.zzl.geo.common;

import cn.hutool.core.lang.Validator;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.util.StringUtils;

import java.net.InetAddress;

/**
 * 客户端 IP 解析工具（IP 归属地查询与开放平台计费日志共用）。
 */
public final class ClientIp {

    private ClientIp() {
    }

    /** 依次取 X-Forwarded-For 中第一个非内网地址 → X-Real-IP → remoteAddr */
    public static String resolve(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(xff)) {
            for (String candidate : xff.split(",")) {
                String ip = stripScope(candidate.trim());
                if (ip.isEmpty() || !isValidIp(ip)) {
                    continue;
                }
                InetAddress addr = parseLiteral(ip);
                if (addr != null && !isReserved(addr)) {
                    return ip;
                }
            }
        }
        String realIp = request.getHeader("X-Real-IP");
        if (StringUtils.hasText(realIp) && isValidIp(realIp)) {
            return stripScope(realIp.trim());
        }
        return stripScope(request.getRemoteAddr());
    }

    public static String stripScope(String ip) {
        if (ip == null) {
            return null;
        }
        // IPv6 本地链路地址带 zone（fe80::1%eth0），mmdb 不识别，直接去掉
        int zone = ip.indexOf('%');
        return zone > 0 ? ip.substring(0, zone) : ip;
    }

    public static InetAddress parseLiteral(String ip) {
        try {
            // 已通过 isValidIp 校验为字面量，不会触发 DNS 解析
            return InetAddress.getByName(ip);
        } catch (Exception e) {
            return null;
        }
    }

    /** IPv4/IPv6 字面量校验（拦截域名等非 IP 输入，避免 getByName 触发 DNS 解析） */
    public static boolean isValidIp(String ip) {
        return Validator.isIpv4(ip) || Validator.isIpv6(ip);
    }

    /** 内网/保留地址判定（v4 私有段 + v6 环回/链路/唯一本地 + CGNAT 等） */
    public static boolean isReserved(InetAddress addr) {
        if (addr == null) {
            return true;
        }
        if (addr.isAnyLocalAddress() || addr.isLoopbackAddress() || addr.isLinkLocalAddress()
                || addr.isSiteLocalAddress() || addr.isMulticastAddress()) {
            return true;
        }
        byte[] b = addr.getAddress();
        if (b.length == 4) {
            // 100.64.0.0/10（CGNAT）、0.0.0.0/8、广播 255.255.255.255
            return (b[0] == 100 && (b[1] & 0xC0) == 64) || b[0] == 0 || (b[0] == -1 && b[1] == -1 && b[2] == -1 && b[3] == -1);
        }
        if (b.length == 16) {
            // fc00::/7 唯一本地地址（v6 私有段，InetAddress 未直接提供）
            return (b[0] & 0xFE) == 0xFC;
        }
        return false;
    }
}
