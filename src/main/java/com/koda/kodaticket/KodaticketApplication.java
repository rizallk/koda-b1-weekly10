package com.koda.kodaticket;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class KodaticketApplication {

	public static void main(String[] args) {
		SpringApplication.run(KodaticketApplication.class, args);
	}

}
