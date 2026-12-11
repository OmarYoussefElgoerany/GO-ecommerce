package com.go.go_ecommerce;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class GoEcommerceApplication {

	public static void main(String[] args) {
		SpringApplication.run(GoEcommerceApplication.class, args);
	}

}
