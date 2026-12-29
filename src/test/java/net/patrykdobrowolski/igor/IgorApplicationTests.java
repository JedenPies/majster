package net.patrykdobrowolski.igor;

import net.dv8tion.jda.api.JDA;
import net.patrykdobrowolski.igor.adapter.discord.DiscordMessageListener;
import net.patrykdobrowolski.igor.port.DiscordMessageSender;
import net.patrykdobrowolski.igor.tools.DiscordMessagingTool;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class IgorApplicationTests {

	@Autowired
	private ApplicationContext context;

	@Test
	void contextLoads() {
	}

	@Test
	void shouldNotCreateDiscordBeansWhenBotTokenIsNotConfigured() {
		assertThat(context.getBeanNamesForType(JDA.class)).isEmpty();
		assertThat(context.getBeanNamesForType(DiscordMessageListener.class)).isEmpty();
		assertThat(context.getBeanNamesForType(DiscordMessageSender.class)).isEmpty();
		assertThat(context.getBeanNamesForType(DiscordMessagingTool.class)).isEmpty();
	}

}

