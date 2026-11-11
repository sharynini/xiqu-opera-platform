package com.xiqu.xiquplatform.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.RequestAttribute;

/**
 * Swagger / OpenAPI 接口文档配置
 *
 * <p>开发环境访问 http://localhost:8081/swagger-ui.html 。需要登录的接口：先调用「用户 → 登录」拿到 accessToken，
 * 再点右上角 Authorize 填入（不用加 Bearer 前缀），之后的请求会自动携带令牌。</p>
 */
@Configuration
public class OpenApiConfig {

    private static final String BEARER = "bearerAuth";

    static {
        // userId 等由 JWT 拦截器解析后放入请求属性，不是客户端参数，不在文档中展示
        SpringDocUtils.getConfig().addAnnotationsToIgnore(RequestAttribute.class);
    }

    @Bean
    public OpenAPI xiquOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("戏曲文化交流平台 API")
                        .version("v1")
                        .description("剧目浏览、AI 知识问答（RAG + 多轮对话）、个性化推荐、社区与管理后台接口。\n\n"
                                + "鉴权方式：JWT。登录后在 Authorize 中填入 accessToken。"
                                + "标注「管理后台」的接口仅 admin 角色可调用。")
                        .contact(new Contact().name("戏曲文化交流平台")))
                .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }
}
