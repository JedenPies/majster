package net.patrykdobrowolski.igor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class IgorApplication {

	public static void main(String[] args) {
		SpringApplication.run(IgorApplication.class, args);
	}

}

