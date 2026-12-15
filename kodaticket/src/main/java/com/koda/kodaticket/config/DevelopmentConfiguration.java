package com.koda.kodaticket.config;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import com.koda.kodaticket.ticket.config.TicketProperties;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Configuration(proxyBeanMethods = false)
@Profile("dev")
public class DevelopmentConfiguration {

  @Bean
  public ApplicationRunner developmentStartupLogger(
      TicketProperties properties) {
    return args -> {
      log.info("Development environment is active");

      log.info("Ticket configuration: maxPageSize={}", properties.maxPageSize());
    };
  }
}