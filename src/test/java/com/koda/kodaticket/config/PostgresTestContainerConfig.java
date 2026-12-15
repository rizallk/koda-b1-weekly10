package com.koda.kodaticket.config;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

@TestConfiguration(proxyBeanMethods = false)
public class PostgresTestContainerConfig {

  @Bean
  @ServiceConnection
  PostgreSQLContainer postgresContainer() {
    PostgreSQLContainer container = new PostgreSQLContainer("postgres:18");
    container
        .withDatabaseName("kodaticket_test")
        .withUsername("test_user")
        .withPassword("test_pass");
    return container;
  }
}