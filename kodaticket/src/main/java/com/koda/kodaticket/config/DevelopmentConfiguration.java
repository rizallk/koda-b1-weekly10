package com.koda.kodaticket.config;

import org.springframework.aop.support.AopUtils;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import com.koda.kodaticket.ticket.config.TicketProperties;
import com.koda.kodaticket.ticket.service.TicketService;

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

  @Bean
  @ConditionalOnProperty(prefix = "kodaticket.demo", name = "proxy-enabled", havingValue = "true")
  public ApplicationRunner proxyDemonstracion(TicketService ticketService) {
    return args -> {
      log.info("[DEMO] Is AOP Proxy: {}", AopUtils.isAopProxy(ticketService));
      log.info("[DEMO] Is CGLIB Proxy: {}", AopUtils.isCglibProxy(ticketService));

      // CASE 1
      log.info("[DEMO] Case 1: Direct proxy invocation");
      var directResult = ticketService.findById(1L);
      log.info("[DEMO] Case 1: Ticket found: {}", directResult.isPresent());

      // Case 2
      log.info("[DEMO] Case 2: Self-Invocation");
      var selfResult = ticketService.findByIdViaSelfInvocation(1L);
      log.info("[DEMO] Case 2: Ticket found: {}", selfResult.isPresent());
    };
  }
}