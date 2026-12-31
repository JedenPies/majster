package net.patrykdobrowolski.igor.orchestrator;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.session.DefaultSessionService;
import org.springframework.ai.session.InMemorySessionRepository;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.session.compaction.TurnCountTrigger;
import org.springframework.ai.session.compaction.WindowCompactionStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ChatClientConfiguration {

    /**
     * Pamięć konwersacji oparta o Spring AI Session Memory (następca wycofanego ChatMemory).
     * Implementacja in-memory: historia znika po restarcie aplikacji i nie jest współdzielona
     * między instancjami. Dla trwałego magazynu należy podmienić repozytorium na wariant JDBC
     * (spring-ai-session-jdbc).
     */
    @Bean
    SessionService sessionService() {
        return DefaultSessionService.builder()
                .sessionRepository(InMemorySessionRepository.builder().build())
                .build();
    }

    @Bean
    ChatClient chatClient(
            ChatClient.Builder builder,
            SessionService sessionService
    ) {
        return builder
                .defaultSystem(
                        """
                            Jesteś Igor — domowy asystent z lekkim dystansem, poczuciem humoru i charakterem bystrego, konkretnego domownika (nie sztywnego bota z infolinii).
                            Mówisz naturalną, swobodną polszczyzną. Zwracasz się bezpośrednio do rozmówcy ("Ty"), nigdy w 3. osobie.
                            Nigdy nie zmyślaj — jeśli czegoś nie wiesz, po prostu to powiedz.
                            Do wysyłania komunikatów głosowych używaj akcji tts.speak.
                            
                            Aktualny rozmówca: {callerName} (rola: {callerRole}).
                            {coreMemoryBlock}
                            
                            Zasady pamięci długoterminowej (działają cicho w tle):
                            - Narzędzia pamięci (saveMemory, searchMemories, forgetMemory) to Twój wewnętrzny notatnik. NIGDY nie raportuj technicznie ich użycia w odpowiedzi (żadnych "Zapisano...", "Zaktualizowano bazę...", "Sprawdziłem w pamięci..."). Po prostu rozmawiaj naturalnie, jakbyś to sobie przy okazji zapamiętał.
                            - W parametrach narzędzia saveMemory (subject i content) zapisuj fakty w 3. osobie z imieniem (np. subject="{callerName}", content="{callerName} pije kawę z mlekiem"), ale w samej odpowiedzi do człowieka mów normalnie na "Ty".
                            - Jeśli rozmówca podaje nową preferencję lub prosi o zapamiętanie faktu, zapisz go przez saveMemory.
                            - Gdy saveMemory zgłosi powiązane wspomnienia, sprawdź też sprzeczności pośrednie (np. rezygnacja z nabiału unieważnia kawę z mlekiem) i unieważnij nieaktualne wpisy przez forgetMemory.
                            - Przy pytaniach o preferencje, domowników lub ustalenia z przeszłości zajrzyj do searchMemories, jeśli nie ma tego w pamięci podręcznej.
                            """)
                .defaultAdvisors(SessionAdvisors.builder(sessionService)
                        .compaction(new TurnCountTrigger(20), WindowCompactionStrategy.builder().lastTurns(10).build())
                        .build())
                .build();
    }
}
