package com.noframe.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * SpringDoc OpenAPI 文档配置。
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI noframeOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("NOFRAME API")
                .description("NOFRAME 个人数字实验室接口文档")
                .version("1.0.0")
                .contact(new Contact().name("NOFRAME")));
    }
}
