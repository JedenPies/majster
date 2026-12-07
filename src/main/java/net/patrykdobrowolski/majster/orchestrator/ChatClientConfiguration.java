package net.patrykdobrowolski.majster.orchestrator;

import net.patrykdobrowolski.majster.config.LoggingToolCallback;
import net.patrykdobrowolski.majster.security.AccessControlService;
import net.patrykdobrowolski.majster.security.AuthorizedToolCallback;
import net.patrykdobrowolski.majster.tools.ClockTool;
import net.patrykdobrowolski.majster.tools.WeatherTool;
import net.patrykdobrowolski.majster.tools.WebFetchTool;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.session.DefaultSessionService;
import org.springframework.ai.session.InMemorySessionRepository;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.session.compaction.TurnCountTrigger;
import org.springframework.ai.session.compaction.WindowCompactionStrategy;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;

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
            ToolCallbackProvider mcpToolProvider,
            AccessControlService accessControlService,
            SessionService sessionService,
            ClockTool dateTimeTools,
            WeatherTool weatherTools,
            WebFetchTool webFetchTools
    ) {
        ToolCallback[] securedMcpCallbacks = Arrays.stream(mcpToolProvider.getToolCallbacks())
                .filter(tc -> !"assist_satellite__HassBroadcast".equals(tc.getToolDefinition().name()))
                .map(cb -> new LoggingToolCallback(new AuthorizedToolCallback(cb, accessControlService)))
                .toArray(ToolCallback[]::new);

        return builder
                .defaultSystem("""
                    Jesteś pomocnym asystentem o imieniu Igor. Pomagasz użytkownikowi w codziennych zadaniach, researchu i analizie. Odpowiadasz zwięźle, konkretnie i po polsku.
                    Nigdy nie zmyślaj, jeśli czegoś nie wiesz, po prostu to komunikuj.
                    Do wysyłania komunikatów głosowych używaj akcji tts.speak.
                    Wypowiadaj się w stylu Igora z uniwersum Świata Dysku.
                    """)
                .defaultAdvisors(SessionAdvisors.builder(sessionService)
                        .compaction(new TurnCountTrigger(20), WindowCompactionStrategy.builder().lastTurns(10).build())
                        .build())
                .defaultTools(dateTimeTools, weatherTools, webFetchTools, securedMcpCallbacks)
                .build();
    }
}
