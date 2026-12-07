package net.patrykdobrowolski.majster.orchestrator;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.patrykdobrowolski.majster.security.AppUser;
import net.patrykdobrowolski.majster.security.CallerContext;
import net.patrykdobrowolski.majster.security.UserRepository;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrchestratorService {

    private final ChatClient chatClient;
    private final UserRepository userRepository;

    /**
     * Procesuje wiadomość od użytkownika w ramach konkretnej konwersacji (np. kanału/wątku na Discordzie).
     * Izolacja historii per konwersacja odbywa się poprzez identyfikator sesji (conversationId)
     * przekazywany do domyślnie zarejestrowanych Session Advisors (Spring AI Session Memory).
     * Uwaga: nie należy równolegle przetwarzać dwóch wiadomości z tym samym conversationId.
     *
     * @param conversationId unikalny identyfikator wątku konwersacyjnego (np. ID kanału Discord)
     * @param message treść wiadomości użytkownika
     * @return odpowiedź wygenerowana przez model LLM
     */
    public String processMessage(String conversationId, String message, String authorId) {
        log.info("Przetwarzanie wiadomości dla sesji {}: {}", conversationId, message);

        AppUser caller = userRepository.findByDiscordUserId(authorId)
                .orElseGet(() -> CallerContext.resolve(null));

        try {
            return this.chatClient.prompt()
                    .user(message)
                    .advisors(SessionAdvisors.session(conversationId))
                    .toolContext(CallerContext.asToolContextMap(caller))
                    .call()
                    .content();
        } catch (Exception e) {
            log.error("Błąd podczas komunikacji z modelem LLM dla sesji {}", conversationId, e);
            return "Przepraszam, napotkałem problem podczas przetwarzania Twojego pytania: " + e.getMessage();
        }
    }
}
