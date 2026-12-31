package com.zzl.sooboo.api.vo;

/**
 * Sooboo hello 接口响应数据
 */
public record HelloResponseVO(
        String name,
        String message,
        String serviceName,
        String port
) {
}
