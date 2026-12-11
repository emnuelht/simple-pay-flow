package com.api.SimplePayFlow;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class SimplePayFlowApplication {

	public static void main(String[] args) {
		SpringApplication.run(SimplePayFlowApplication.class, args);
	}

}
