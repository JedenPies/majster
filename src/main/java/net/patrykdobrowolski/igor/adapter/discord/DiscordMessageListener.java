package net.patrykdobrowolski.igor.adapter.discord;

import lombok.extern.slf4j.Slf4j;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.patrykdobrowolski.igor.config.DiscordBotEnabledCondition;
import net.patrykdobrowolski.igor.model.AppUser;
import net.patrykdobrowolski.igor.model.ExternalUserSource;
import net.patrykdobrowolski.igor.port.OrchestratorService;
import net.patrykdobrowolski.igor.port.UserRepository;
import net.patrykdobrowolski.igor.security.CallerContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Component
@Conditional(DiscordBotEnabledCondition.class)
public class DiscordMessageListener extends ListenerAdapter {

    private static final String PLACEHOLDER_USER_ID = "twoje_id_uzytkownika";

    private final OrchestratorService orchestratorService;
    private final UserRepository userRepository;
    private final JDA jda;
    private final Set<String> allowedUserIds;

    public DiscordMessageListener(
            OrchestratorService orchestratorService,
            UserRepository userRepository,
            JDA jda,
            @Value("${discord.allowed-user-ids}") String allowedUserIds) {
        this.orchestratorService = orchestratorService;
        this.userRepository = userRepository;
        this.jda = jda;
        this.allowedUserIds = parseAllowedUserIds(allowedUserIds);
    }

    /**
     * Parsuje konfigurację dozwolonych użytkowników z wartości rozdzielonej przecinkami
     * (np. "123456789012345678,987654321098765432"), umożliwiając nasłuchiwanie
     * przez bota na więcej niż jednego użytkownika Discorda.
     */
    private static Set<String> parseAllowedUserIds(String rawAllowedUserIds) {
        if (rawAllowedUserIds == null || rawAllowedUserIds.isBlank()) {
            return Set.of();
        }

        return Arrays.stream(rawAllowedUserIds.split(","))
                .map(String::trim)
                .filter(id -> !id.isBlank())
                .filter(id -> !id.equals(PLACEHOLDER_USER_ID))
                .collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public void onMessageReceived(MessageReceivedEvent event) {
        // Ignoruj wiadomości wysłane przez boty (w tym przez samego siebie)
        if (event.getAuthor().isBot()) {
            return;
        }

        boolean isDirectMessage = !event.isFromGuild();
        boolean isMentioned = event.getMessage().getMentions().isMentioned(
                event.getJDA().getSelfUser(),
                Message.MentionType.USER
        );
        boolean isReplyToBot = event.getMessage().getReferencedMessage() != null
                && event.getMessage().getReferencedMessage().getAuthor().equals(event.getJDA().getSelfUser());

        if (!isDirectMessage && !isMentioned && !isReplyToBot) {
            return;
        }

        // opcjonalnie: usuń sam tag <@BOT_ID> z treści promptu przed wysłaniem do LLM
        String cleanPrompt = event.getMessage().getContentRaw()
                .replaceAll("<@!?" + event.getJDA().getSelfUser().getId() + ">", "")
                .trim();

        String authorId = event.getAuthor().getId();

        // Filtrowanie użytkowników na podstawie konfiguracji bezpieczeństwa (DISCORD_ALLOWED_USER_IDS)
        if (allowedUserIds.isEmpty()) {
            log.warn("DISCORD_ALLOWED_USER_IDS nie jest ustawiony! Bot ignoruje wiadomości dla bezpieczeństwa.");
            return;
        }

        if (!allowedUserIds.contains(authorId)) {
            log.warn("Zablokowano zapytanie od nieautoryzowanego użytkownika: {} ({})",
                    event.getAuthor().getName(), authorId);
            return;
        }

        String messageContent = event.getMessage().getContentRaw();
        String channelId = event.getChannel().getId();

        log.info("Odebrano wiadomość od {} w kanale {}: {}", event.getAuthor().getName(), channelId, messageContent);

        AppUser caller = userRepository.findByExternalId(ExternalUserSource.DISCORD, authorId)
                .orElseGet(() -> CallerContext.resolve(null));

        // Wywołanie orkiestratora z przekazaniem ID kanału/wątku jako ID konwersacji (izolacja sesji pamięci)
        String response = orchestratorService.processMessage(channelId, messageContent, caller);

        // Odesłanie odpowiedzi do tego samego kanału (z podziałem na fragmenty <= 2000 znaków i bez pingów)
        for (String chunk : DiscordMessageUtils.split(response)) {
            event.getChannel().sendMessage(chunk)
                    .setAllowedMentions(DiscordMessageUtils.NO_MENTIONS)
                    .queue(
                            success -> log.debug("Pomyślnie wysłano odpowiedź do kanału {}", channelId),
                            failure -> log.error("Błąd podczas wysyłania odpowiedzi do kanału {}", channelId, failure)
                    );
        }
    }

    /**
     * Listener rejestrujemy dopiero po starcie aplikacji (a nie w {@code JDABuilder}), aby uniknąć cyklu zależności:
     * JDA -> listener -> orkiestrator -> narzędzia -> sender -> JDA.
     */
    @EventListener(ApplicationReadyEvent.class)
    public void registerListener() {
        jda.addEventListener(this);
    }
}
