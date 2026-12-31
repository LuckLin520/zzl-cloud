package com.zzl.geo.platform.web;

import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.router.SaRouter;
import cn.dev33.satoken.stp.StpUtil;
import com.zzl.commonbase.constant.CommonConst;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 全局 Sa-Token 登录拦截（与 sooboo 的 SaTokenConfigure 同款）。
 * <p>
 * 排除项：文档端点（{@link CommonConst#SWAGGER_URI_CONST}，另由 ProdDocsGuardConfig 做 404 守卫）、
 * 开放 API /ip/** 与 /division/**（面向外部客户，走 ApiKeyInterceptor 的 X-API-Key 计费鉴权，无会话）、
 * 门户公开端点。/portal/** 的 ADMIN 角色校验与禁用踢出仍在 PortalAuthInterceptor。
 */
@Configuration
public class SaTokenConfigure implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new SaInterceptor(handler -> {
            SaRouter.match("/**")
                    .notMatch(CommonConst.SWAGGER_URI_CONST)
                    .notMatch("/ip/**", "/division/**")
                    .notMatch("/portal/auth/login", "/portal/auth/register", "/portal/auth/sendCode", "/portal/products")
                    .check(r -> StpUtil.checkLogin());
        })).addPathPatterns("/**");
    }
}
