package net.patrykdobrowolski.majster.adapter.discord;

import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.requests.GatewayIntent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DiscordConfig {

    private static final Logger log = LoggerFactory.getLogger(DiscordConfig.class);

    @Bean
    public JDA jda(
            @Value("${discord.bot-token}") String botToken,
            DiscordMessageListener messageListener) {
        
        log.info("Inicjalizacja bota Discord (JDA)...");

        if (botToken == null || botToken.isBlank() || botToken.equals("twoj_token_bota_discord")) {
            log.warn("DISCORD_BOT_TOKEN nie został skonfigurowany lub jest domyślny. Discord Bot NIE zostanie uruchomiony poprawnie!");
            return null;
        }

        try {
            return JDABuilder.createDefault(botToken)
                    .enableIntents(
                            GatewayIntent.GUILD_MESSAGES,
                            GatewayIntent.DIRECT_MESSAGES,
                            GatewayIntent.MESSAGE_CONTENT
                    )
                    .addEventListeners(messageListener)
                    .build();
        } catch (Exception e) {
            log.error("Nie udało się zainicjalizować bota Discord (JDA)", e);
            throw new IllegalStateException("Błąd startu JDA", e);
        }
    }
}
