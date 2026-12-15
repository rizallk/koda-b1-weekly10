package com.koda.kodaticket.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;

@Configuration(proxyBeanMethods = false)
public class OpenApiConfiguration {
  @Bean
  public OpenAPI ticketOpenAPI() {
    return new OpenAPI()
        .info(new Info().title("KodaTicket").description("Helpdesk Management System").version("v1"));
  }
}
