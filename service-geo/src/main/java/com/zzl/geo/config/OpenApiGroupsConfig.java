package com.zzl.geo.config;

import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * OpenAPI 分组：
 * <ul>
 *     <li>open 组（所有环境）：仅计费商品对应的公开查询接口（/ip/**、/division/**、/portal/products），
 *         门户文档页数据源——用户端页面始终只能拿到这一份；</li>
 *     <li>default 全量组（仅非 prod）：common-app SwaggerConfig 提供，开发环境 Knife4j/网关聚合调试用；
 *         prod 下通过 zzl.openapi.default-group.enabled=false 关闭。</li>
 * </ul>
 */
@Configuration
public class OpenApiGroupsConfig {

    @Bean
    public GroupedOpenApi openGroup() {
        return GroupedOpenApi.builder()
                .group("open")
                .pathsToMatch("/ip/**", "/division/**", "/portal/products")
                .build();
    }
}
