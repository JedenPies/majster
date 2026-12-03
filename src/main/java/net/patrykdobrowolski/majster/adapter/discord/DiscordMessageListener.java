package net.patrykdobrowolski.majster.adapter.discord;

import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.patrykdobrowolski.majster.orchestrator.OrchestratorService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class DiscordMessageListener extends ListenerAdapter {

    private static final Logger log = LoggerFactory.getLogger(DiscordMessageListener.class);

    private final OrchestratorService orchestratorService;
    private final String allowedUserId;

    public DiscordMessageListener(
            OrchestratorService orchestratorService,
            @Value("${discord.allowed-user-id}") String allowedUserId) {
        this.orchestratorService = orchestratorService;
        this.allowedUserId = allowedUserId;
    }

    @Override
    public void onMessageReceived(MessageReceivedEvent event) {
        // Ignoruj wiadomości wysłane przez boty (w tym przez samego siebie)
        if (event.getAuthor().isBot()) {
            return;
        }

        String authorId = event.getAuthor().getId();

        // Filtrowanie użytkowników na podstawie konfiguracji bezpieczeństwa (DISCORD_ALLOWED_USER_ID)
        if (allowedUserId != null && !allowedUserId.isBlank() && !allowedUserId.equals("twoje_id_uzytkownika")) {
            if (!authorId.equals(allowedUserId)) {
                log.warn("Zablokowano zapytanie od nieautoryzowanego użytkownika: {} ({})", 
                        event.getAuthor().getName(), authorId);
                return;
            }
        } else {
            log.warn("DISCORD_ALLOWED_USER_ID nie jest ustawiony! Bot ignoruje wiadomości dla bezpieczeństwa.");
            return;
        }

        String messageContent = event.getMessage().getContentRaw();
        String channelId = event.getChannel().getId();

        log.info("Odebrano wiadomość od {} w kanale {}: {}", event.getAuthor().getName(), channelId, messageContent);

        // Wywołanie orkiestratora z przekazaniem ID kanału/wątku jako ID konwersacji (izolacja sesji pamięci)
        String response = orchestratorService.processMessage(channelId, messageContent);

        // Odesłanie odpowiedzi do tego samego kanału
        event.getChannel().sendMessage(response).queue(
                success -> log.debug("Pomyślnie wysłano odpowiedź do kanału {}", channelId),
                failure -> log.error("Błąd podczas wysyłania odpowiedzi do kanału {}", channelId, failure)
        );
    }
}
