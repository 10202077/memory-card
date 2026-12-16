package com.thy.memorycard.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 全局声明 X-User-Id：/user/** 的共同前置条件；只影响文档，运行时鉴权仍由拦截器负责。 */
@Configuration
public class OpenApiConfig {

    public static final String USER_ID_HEADER = "X-User-Id";

    @Bean
    public OpenAPI memoryCardOpenAPI() {
        return new OpenAPI()
                .info(new Info().title("memory-card API").version("1.0"))
                .components(new Components().addSecuritySchemes(USER_ID_HEADER,
                        new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER)
                                .name(USER_ID_HEADER)))
                .addSecurityItem(new SecurityRequirement().addList(USER_ID_HEADER));
    }
}
