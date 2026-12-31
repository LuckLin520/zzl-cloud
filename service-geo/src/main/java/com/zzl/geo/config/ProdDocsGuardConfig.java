package com.zzl.geo.config;

import com.zzl.commonbase.constant.CommonConst;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.lang.NonNull;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * prod 文档守卫（geo.docs.hide-full=true，仅 prod 开启）——"全部禁用 + 白名单放行"的唯一出口：
 * <ul>
 *     <li>放行：/v3/api-docs/open（门户文档页数据源）、/v3/api-docs/swagger-config（分组发现）；</li>
 *     <li>404：无分组全量 /v3/api-docs、default 等任何其他分组、doc.html 及 knife4j/swagger-ui 静态资源。
 *         实测 knife4j-next fork 下 knife4j.enable=false / springdoc.swagger-ui.enabled=false 均拦不住
 *         UI 端点（doc.html、/swagger-ui/**、/webjars/** 照常 200），必须在此拦。</li>
 * </ul>
 * 与 sooboo 的区别：sooboo 的 {@link CommonConst#SWAGGER_URI_CONST} 用于 SaInterceptor 的<b>登录排除</b>
 * （文档匿名可访问）；geo 门户文档页需要匿名拉取 open 组，其余文档端点要求"隐藏"而非"鉴权"——
 * 404 不暴露端点存在性，401 则相反，故不用 Sa-Token 拦截器。
 * dev 不启用此守卫，开发者可用全量文档调试。
 */
@Configuration
@ConditionalOnProperty(prefix = "geo.docs", name = "hide-full", havingValue = "true")
public class ProdDocsGuardConfig implements WebMvcConfigurer {

    /** springdoc 的 swagger-ui 端点不在 SWAGGER_URI_CONST 内，且本 fork 下该开关失效，需一并拦截 */
    private static final String[] SWAGGER_UI_URI = {"/swagger-ui/**"};

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull Object handler) throws Exception {
                String uri = request.getRequestURI();
                boolean allowed = uri.equals("/v3/api-docs/open") || uri.equals("/v3/api-docs/swagger-config");
                if (!allowed) {
                    response.sendError(HttpServletResponse.SC_NOT_FOUND);
                }
                return allowed;
            }
        }).addPathPatterns(CommonConst.SWAGGER_URI_CONST).addPathPatterns(SWAGGER_UI_URI);
    }
}
