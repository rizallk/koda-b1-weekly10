package com.koda.kodadesk.storage.config;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.koda.kodadesk.storage.service.FileStorageService;

@Configuration(proxyBeanMethods = false)
public class FileStorageConfiguration {
  @Bean
  public ApplicationRunner storageInitializer(FileStorageService storageService) {
    return args -> {
      storageService.initialize();
    };
  }
}
