package net.patrykdobrowolski.igor.tools;

import lombok.extern.slf4j.Slf4j;
import net.patrykdobrowolski.igor.config.DiscordBotEnabledCondition;
import net.patrykdobrowolski.igor.config.DiscordMessagingProperties;
import net.patrykdobrowolski.igor.model.AppUser;
import net.patrykdobrowolski.igor.port.DiscordMessageSender;
import net.patrykdobrowolski.igor.port.DiscordRecipientResolver;
import net.patrykdobrowolski.igor.port.DiscordRecipientResolver.RecipientResolution;
import net.patrykdobrowolski.igor.security.CallerContext;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.context.annotation.Conditional;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

@Slf4j
@Component
@Conditional(DiscordBotEnabledCondition.class)
public class DiscordMessagingTool implements HouseholdAITool {

    private final DiscordMessageSender sender;
    private final DiscordMessagingProperties properties;
    private final DiscordRecipientResolver recipientResolver;

    public DiscordMessagingTool(
            DiscordMessageSender sender,
            DiscordMessagingProperties properties,
            DiscordRecipientResolver recipientResolver
    ) {
        this.sender = sender;
        this.properties = properties;
        this.recipientResolver = recipientResolver;
    }

    @Tool(description = "Zwraca listę osób (do wiadomości prywatnych DM) oraz nazw kanałów na Discordzie, " +
            "na które Igor może wysyłać wiadomości. Wywołaj przed wysłaniem, jeśli nie masz pewności co do dokładnej nazwy.")
    public String listDiscordTargets() {
        List<String> users = recipientResolver.listRecipientNames();
        List<String> channels = properties.channels().keySet().stream()
                .sorted()
                .toList();

        return """
                Dostępne osoby (DM): %s
                Dostępne kanały: %s
                """.formatted(
                users.isEmpty() ? "(brak)" : String.join(", ", users),
                channels.isEmpty() ? "(brak)" : String.join(", ", channels)
        );
    }

    @Tool(description = "Wysyła prywatną wiadomość (DM) na Discordzie do wskazanej osoby z domowników.")
    public String sendDiscordDirectMessage(
            @ToolParam(description = "Imię lub nazwa odbiorcy z listy dostępnych osób, np. 'Patryk' lub 'Ania'") String recipientName,
            @ToolParam(description = "Treść wiadomości do wysłania") String message,
            ToolContext toolContext
    ) {
        if (message == null || message.isBlank()) {
            return "ERROR: Treść wiadomości nie może być pusta.";
        }

        AppUser caller = CallerContext.resolve(toolContext);
        RecipientResolution resolution = recipientResolver.resolve(recipientName);
        switch (resolution.status()) {
            case NOT_FOUND -> {
                return "ERROR: Nie znam odbiorcy '" + recipientName + "'. Użyj listDiscordTargets, aby sprawdzić dostępne imiona.";
            }
            case AMBIGUOUS -> {
                return "ERROR: Nazwa '" + recipientName + "' jest niejednoznaczna (pasuje do wielu kont Discord). Nie wysłano wiadomości.";
            }
            case FOUND -> {
                // kontynuuj wysyłkę
            }
        }

        try {
            sender.sendDirectMessage(resolution.discordUserId(), message);
            log.info("Wysłano DM na Discorda do '{}' (zlecił: {})", recipientName, caller.name());
            return "Wysłano prywatną wiadomość na Discordzie do: " + recipientName;
        } catch (Exception e) {
            log.error("Błąd wysyłki DM do '{}' (id={})", recipientName, resolution.discordUserId(), e);
            return "ERROR: Nie udało się wysłać wiadomości DM do " + recipientName + ". Szczegóły zapisano w logach.";
        }
    }

    @Tool(description = "Wysyła wiadomość na wskazany kanał tekstowy Discorda.")
    public String sendDiscordChannelMessage(
            @ToolParam(description = "Nazwa kanału z listy dostępnych kanałów (patrz listDiscordTargets), np. 'domowy'") String channelName,
            @ToolParam(description = "Treść wiadomości do wysłania") String message,
            ToolContext toolContext
    ) {
        if (message == null || message.isBlank()) {
            return "ERROR: Treść wiadomości nie może być pusta.";
        }

        AppUser caller = CallerContext.resolve(toolContext);
        String normalized = channelName == null
                ? ""
                : channelName.trim().toLowerCase(Locale.ROOT).replaceFirst("^#", "");
        String channelId = properties.channels().get(normalized);
        if (channelId == null) {
            return "ERROR: Nieznany kanał '" + channelName + "'. Użyj listDiscordTargets, aby sprawdzić dostępne kanały.";
        }

        try {
            sender.sendChannelMessage(channelId, message);
            log.info("Wysłano wiadomość na kanał Discord '{}' (zlecił: {})", normalized, caller.name());
            return "Wysłano wiadomość na kanał #" + normalized;
        } catch (Exception e) {
            log.error("Błąd wysyłki na kanał '{}' (id={})", normalized, channelId, e);
            return "ERROR: Nie udało się wysłać wiadomości na kanał #" + normalized + ". Szczegóły zapisano w logach.";
        }
    }
}
