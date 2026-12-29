package net.patrykdobrowolski.igor.config;

import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.type.AnnotatedTypeMetadata;

/**
 * Warunek: komponenty zależne od Discorda (bean {@code JDA}, listener, sender, narzędzie wysyłki)
 * powstają tylko wtedy, gdy skonfigurowano prawdziwy token bota
 * ({@code discord.bot-token} nie jest pusty ani domyślnym placeholderem).
 * Dzięki temu aplikacja startuje poprawnie (np. lokalnie lub w testach) bez połączenia z Discordem.
 */
public class DiscordBotEnabledCondition implements Condition {

    public static final String PLACEHOLDER_TOKEN = "twoj_token_bota_discord";

    @Override
    public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
        return isUsableToken(context.getEnvironment().getProperty("discord.bot-token"));
    }

    public static boolean isUsableToken(String token) {
        return token != null && !token.isBlank() && !PLACEHOLDER_TOKEN.equals(token.trim());
    }
}
