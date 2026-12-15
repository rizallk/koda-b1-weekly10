package com.koda.kodaticket.storage.config;

import org.apache.tika.Tika;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Configuration(proxyBeanMethods = false)
public class FileDetectionConfiguration {

  @Bean
  @Lazy
  public Tika tika() {
    log.info("Initializing Apache Tika bean");

    return new Tika();
  }

  // @Bean
  // @Profile("dev")
  // @DependsOn("taka")
  // public ApplicationRunner tikaDemoRunner(
  // ObjectProvider<Tika> provider) {
  // return args -> {
  // if (args.containsOption("demo-tika")) {
  // provider.getObject();
  // log.info("Apache Tika bean requested");
  // }
  // };
  // }
}
