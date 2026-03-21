package com.nuba.nuba_backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class NubaBackendApplication {

	/**
	 * Bootstraps the Spring Boot application.
	 */
	public static void main(String[] args) {
		SpringApplication.run(NubaBackendApplication.class, args);
	}

}
