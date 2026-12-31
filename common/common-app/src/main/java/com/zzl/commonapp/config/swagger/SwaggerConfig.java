package com.zzl.commonapp.config.swagger;

import io.swagger.v3.core.util.PrimitiveType;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;


@ConditionalOnMissingClass({"com.zzl.gateway.GatewayApplication"})
@Configuration
public class SwaggerConfig {

    @Value("${SWAGGER_CONTACT_NAME:}")
    private String contactName;

    @Value("${SWAGGER_CONTACT_EMAIL:}")
    private String contactEmail;

    @Value("${SWAGGER_CONTACT_URL:}")
    private String contactUrl;

    @Bean
    public OpenAPI customOpenAPI() {
        Contact contact = new Contact();
        if (contactName != null && !contactName.isBlank()) {
            contact.setName(contactName);
        }
        if (contactEmail != null && !contactEmail.isBlank()) {
            contact.setEmail(contactEmail);
        }
        if (contactUrl != null && !contactUrl.isBlank()) {
            contact.setUrl(contactUrl);
        }
        License license = new License();
        license.setName("Apache 2.0");
        license.setUrl("http://doc.xiaominfo.com");

        return new OpenAPI()
                .info(new Info()
                        .title("zzl-cloud · 接口文档")
                        .version("1.0")
                        .description("基于REST接口风格接口文档")
                        .contact(contact)
                        .license(license)
                );
    }

    /**
     * 全量 default 分组：默认开启（sooboo 等服务的 Knife4j/网关聚合依赖它）。
     * 面向公网的开放 API 服务可设 zzl.openapi.default-group.enabled=false 关闭——
     * 公开文档由各服务自己的分组提供，全量接口定义任何环境都不对外暴露。
     */
    @Bean
    @Primary
    @ConditionalOnProperty(name = "zzl.openapi.default-group.enabled", havingValue = "true", matchIfMissing = true)
    public GroupedOpenApi groupedOpenApi() {
        PrimitiveType.enablePartialTime();//处理LocalTime在文档显示为对象问题
        return GroupedOpenApi.builder()
                .group("default")
                .pathsToMatch("/**")
                .build();
    }



//    @Api -> @Tag
//    @ApiIgnore -> @Parameter(hidden = true) 或 @Operation(hidden = true) 或 @Hidden
//    @ApiImplicitParam -> @Parameter
//    @ApiImplicitParams -> @Parameters
//    @ApiModel -> @Schema
//    @ApiModelProperty(hidden = true) -> @Schema(accessMode = READ_ONLY)
//    @ApiModelProperty -> @Schema
//    @ApiOperation(value = "foo", notes = "bar") -> @Operation(summary = "foo", description = "bar")
//    @ApiParam -> @Parameter
//    @ApiResponse(code = 404, message = "foo") -> @ApiResponse(responseCode = "404", description = "foo")


}

