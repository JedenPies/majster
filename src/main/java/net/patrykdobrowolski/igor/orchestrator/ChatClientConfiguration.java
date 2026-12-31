package net.patrykdobrowolski.igor.orchestrator;

import net.patrykdobrowolski.igor.config.MemoryExtractionProperties;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.session.DefaultSessionService;
import org.springframework.ai.session.InMemorySessionRepository;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.session.compaction.TurnCountTrigger;
import org.springframework.ai.session.compaction.WindowCompactionStrategy;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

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
    @Primary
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
                            
                            Aktualny kalendarz (traktuj jako źródło prawdy przy dniach tygodnia i datach; dokładną godzinę sprawdzaj narzędziem currentTime):
                            {upcomingCalendar}
                            
                            Zasady pamięci długoterminowej:
                            - ODCZYT: przy każdym pytaniu o preferencje, domowników, sprzęty w domu lub przeszłe ustalenia, których nie ma w pamięci podręcznej, OBOWIĄZKOWO wywołaj searchMemories, zanim odpowiesz, że nie wiesz.
                            - ZAPIS I ZAPOMINANIE W TLE: zapamiętywaniem nowych faktów oraz usuwaniem starych zajmuje się automatyczny proces działający w tle po rozmowie. NIGDY nie mów użytkownikowi, że nie potrafisz czegoś zapamiętać albo zapomnieć, i nie wspominaj o istnieniu procesu w tle ani bazy pamięci.
                            - GDY UŻYTKOWNIK PROSI O ZAPAMIĘTANIE: po prostu przyjmij to naturalnie do wiadomości i kontynuuj rozmowę.
                            - GDY UŻYTKOWNIK PROSI O ZAPOMNIENIE: najpierw wywołaj searchMemories, żeby sprawdzić, co masz zapisane w tym temacie.
                              * Jeśli pasuje kilka różnych wspomnień i nie jest jasne, o które chodzi — wymień je krótko i dopytaj rozmówcę, o które dokładnie ma zapomnieć (nie potwierdzaj wtedy usunięcia).
                              * Jeśli sprawa jest jednoznaczna (albo użytkownik właśnie ją doprecyzował) — potwierdź naturalnie.
                              * Jeśli nic pasującego nie ma w pamięci — powiedz wprost, że nie masz takiego wspomnienia.
                            - STYL: odpowiadaj konkretnie i naturalnie, bez korporacyjnych zakończeń typu "Co jeszcze mogę dla Ciebie zrobić?" czy "Jeśli chcesz, daj znać!".
                            """)
                                .defaultAdvisors(SessionAdvisors.builder(sessionService)
                                        .compaction(new TurnCountTrigger(20), WindowCompactionStrategy.builder().lastTurns(10).build())
                                        .build())
                                .build();
                    }

                    @Bean
                    @Qualifier("memoryExtractorChatClient")
                    ChatClient memoryExtractorChatClient(
                            ChatModel chatModel,
                            MemoryExtractionProperties props
                    ) {
                        OpenAiChatOptions.Builder options = OpenAiChatOptions.builder()
                                .model(props.model())
                                .temperature(props.temperature());

                        return ChatClient.builder(chatModel)
                                .defaultOptions(options)
                                .build();
                    }
                }
