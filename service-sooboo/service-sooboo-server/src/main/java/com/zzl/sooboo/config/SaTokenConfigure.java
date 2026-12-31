package com.zzl.sooboo.config;

import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.router.SaRouter;
import cn.dev33.satoken.stp.StpUtil;
import com.zzl.commonbase.constant.CommonConst;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class SaTokenConfigure implements WebMvcConfigurer {
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new SaInterceptor(handler -> {
            SaRouter.match("/**")    // 拦截的 path 列表，可以写多个 */
                    .notMatch(CommonConst.SWAGGER_URI_CONST)
                    .notMatch("/auth/login", "/auth/regist", "/auth/sendCode", "/auth/logout",
                            "/fencesAuth/login", "/fencesAuth/regist", "/fencesAuth/sendCode", "/fencesAuth/logout")        // 排除掉的 path 列表，可以写多个
                    .check(r -> StpUtil.checkLogin());        // 要执行的校验动作，可以写完整的 lambda 表达式
        })).addPathPatterns("/**");
    }
}
