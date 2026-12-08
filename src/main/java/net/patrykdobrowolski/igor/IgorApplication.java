package net.patrykdobrowolski.igor;

import net.patrykdobrowolski.igor.adapter.db.UserSecurityProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(UserSecurityProperties.class)
public class IgorApplication {

	public static void main(String[] args) {
		SpringApplication.run(IgorApplication.class, args);
	}

}
