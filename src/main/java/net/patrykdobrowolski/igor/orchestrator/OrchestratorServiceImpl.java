package net.patrykdobrowolski.igor.orchestrator;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.patrykdobrowolski.igor.ai.ScopedToolCallbackProvider;
import net.patrykdobrowolski.igor.model.AppUser;
import net.patrykdobrowolski.igor.model.Memory;
import net.patrykdobrowolski.igor.model.Role;
import net.patrykdobrowolski.igor.port.MemoryRepository;
import net.patrykdobrowolski.igor.port.OrchestratorService;
import net.patrykdobrowolski.igor.security.CallerContext;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrchestratorServiceImpl implements OrchestratorService {

    private static final int CORE_MEMORY_LIMIT = 15;

    private final ChatClient chatClient;
    private final MemoryRepository memoryRepository;
    private final List<ScopedToolCallbackProvider> toolProviders;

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
    public String processMessage(String conversationId, String message, AppUser caller) {
        log.info("Przetwarzanie wiadomości dla sesji {}: {}", conversationId, message);

        ToolCallback[] activeCallbacks = toolProviders.stream()
                .filter(provider -> provider.isAllowedFor(caller.role()))
                .flatMap(provider -> Arrays.stream(provider.getToolCallbacks()))
                .toArray(ToolCallback[]::new);

        String coreMemoryBlock = loadCoreMemoryBlock(caller);

        try {
            return this.chatClient.prompt()
                    .system(s -> s
                            .param("callerName", caller.name())
                            .param("callerRole", caller.role().name())
                            .param("coreMemoryBlock", coreMemoryBlock))
                    .tools((Object[]) activeCallbacks)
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

    @Override
    public String processAutonomousTask(AppUser user, String taskId, String instruction) {
        String autonomousPrompt = """
            [ZADANIE ZAPLANOWANE - WYBIŁA GODZINA]
            Zostałeś wybudzony automatycznie w tle. Nikt nie przeczyta Twojej zwykłej odpowiedzi tekstowej — trafi ona wyłącznie do logów aplikacji.
            Jeśli zadanie wymaga przekazania informacji lub przypomnienia człowiekowi, MUSISZ użyć odpowiedniego narzędzia komunikacyjnego (np. wysłać DM lub wiadomość na kanał Discorda).
            Jeśli zadanie to wyłącznie cicha akcja w tle (np. sprawdzenie/wyłączenie urządzenia), wykonaj ją bez wysyłania zbędnych wiadomości.
            Zleceniodawca: %s
            Instrukcja zadania: %s
            """.formatted(user.name(), instruction);

        return processMessage("scheduled-" + taskId, autonomousPrompt, user);
    }

    private String loadCoreMemoryBlock(AppUser caller) {
        if (caller.role() == Role.GUEST) {
            return "";
        }
        try {
            List<Memory> coreMemories = memoryRepository.findCoreMemories(caller.uuid(), CORE_MEMORY_LIMIT);
            if (coreMemories.isEmpty()) {
                return "";
            }
            return "\nPamięć podręczna (zawsze aktywne fakty):\n" + coreMemories.stream()
                    .map(m -> "- [ID: %s | %s] %s".formatted(m.id(), m.subject(), m.content()))
                    .collect(Collectors.joining("\n"));
        } catch (Exception e) {
            log.warn("Nie udało się załadować pamięci podręcznej dla {}", caller.name(), e);
            return "";
        }
    }
}
