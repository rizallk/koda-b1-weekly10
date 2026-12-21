package com.koda.kodadesk.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

@Configuration(proxyBeanMethods = false)
public class OpenApiConfiguration {

  public static final String BEARER_AUTH_SCHEME = "bearerAuth";

  @Bean
  public OpenAPI deskOpenAPI() {
    SecurityScheme jwtScheme = new SecurityScheme()
        .name("Authorization")
        .type(SecurityScheme.Type.HTTP)
        .scheme("bearer")
        .bearerFormat("JWT")
        .in(SecurityScheme.In.HEADER)
        .description("Masukkan JWT accessToken dari POST /api/v1/auth/login (tanpa prefix 'Bearer ')");

    return new OpenAPI()
        .info(new Info()
            .title("KodaDesk API")
            .description("Helpdesk Management System")
            .version("v1"))
        .addSecurityItem(new SecurityRequirement().addList(BEARER_AUTH_SCHEME))
        .components(new Components()
            .addSecuritySchemes(BEARER_AUTH_SCHEME, jwtScheme));
  }
}