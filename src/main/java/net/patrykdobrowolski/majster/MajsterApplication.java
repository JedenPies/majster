package net.patrykdobrowolski.majster;

import net.patrykdobrowolski.majster.adapter.db.UserSecurityProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(UserSecurityProperties.class)
public class MajsterApplication {

	public static void main(String[] args) {
		SpringApplication.run(MajsterApplication.class, args);
	}

}
