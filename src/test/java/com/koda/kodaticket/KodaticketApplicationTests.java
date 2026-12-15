package com.koda.kodaticket;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import com.koda.kodaticket.config.PostgresTestContainerConfig;

@SpringBootTest
@ActiveProfiles("test")
@Import(PostgresTestContainerConfig.class)
class KodaticketApplicationTests {

	@Test
	void contextLoadsWithPostgreSqlAndFlywayMigrations() {
		// Memverifikasi Spring Context, Security FilterChain, Flyway V1-V5, dan
		// ddl-auto: validate
	}
}