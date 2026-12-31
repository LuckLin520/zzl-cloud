package com.zzl.paytest.config;

import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.router.SaRouter;
import cn.dev33.satoken.stp.StpUtil;
import com.zzl.commonbase.constant.CommonConst;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 鉴权拦截配置。
 * <p>
 * 本模块是纯测试服务，入口页面与 /paytest/** 全部放行，其余路径仍保持项目「默认需登录」的约定。
 */
@Configuration
public class SaTokenConfigure implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new SaInterceptor(handler -> {
            SaRouter.match("/**")
                    .notMatch(CommonConst.SWAGGER_URI_CONST)
                    .notMatch("/", "/index.html", "/subscribe.html", "/favicon.ico")
                    .notMatch("/paytest/**")
                    .check(r -> StpUtil.checkLogin());
        })).addPathPatterns("/**");
    }
}
