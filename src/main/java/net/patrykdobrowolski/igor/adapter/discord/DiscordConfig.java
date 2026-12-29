package net.patrykdobrowolski.igor.adapter.discord;

import lombok.extern.slf4j.Slf4j;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.requests.GatewayIntent;
import net.patrykdobrowolski.igor.config.DiscordBotEnabledCondition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
public class DiscordConfig {

    /**
     * Bean {@link JDA} powstaje wyłącznie przy skonfigurowanym tokenie ({@link DiscordBotEnabledCondition}).
     * Bez tokenu nie powstają też komponenty od niego zależne, a aplikacja startuje bez Discorda.
     */
    @Bean
    @Conditional(DiscordBotEnabledCondition.class)
    public JDA jda(@Value("${discord.bot-token}") String botToken) {
        log.info("Inicjalizacja bota Discord (JDA)...");

        try {
            return JDABuilder.createDefault(botToken)
                    .enableIntents(
                            GatewayIntent.GUILD_MESSAGES,
                            GatewayIntent.DIRECT_MESSAGES,
                            GatewayIntent.MESSAGE_CONTENT
                    )
                    .build();
        } catch (Exception e) {
            log.error("Nie udało się zainicjalizować bota Discord (JDA)", e);
            throw new IllegalStateException("Błąd startu JDA", e);
        }
    }
}
