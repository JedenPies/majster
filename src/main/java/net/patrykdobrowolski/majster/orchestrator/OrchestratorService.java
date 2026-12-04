package net.patrykdobrowolski.majster.orchestrator;

import net.patrykdobrowolski.majster.tools.AITool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class OrchestratorService {

    private static final Logger log = LoggerFactory.getLogger(OrchestratorService.class);

    private final ChatClient chatClient;

    public OrchestratorService(ChatClient.Builder chatClientBuilder, List<AITool> tools) {
        ChatMemory chatMemory = MessageWindowChatMemory.builder()
                .chatMemoryRepository(new InMemoryChatMemoryRepository())
                .maxMessages(30)
                .build();

        this.chatClient = chatClientBuilder
                .defaultSystem("""
                    Jesteś pomocnym asystentem o imieniu Majster. Pomagasz użytkownikowi w codziennych zadaniach, researchu i analizie. Odpowiadasz zwięźle, konkretnie i po polsku.
                    Nigdy nie zmyślaj, jeśli czegoś nie wiesz, po prostu to komunikuj.
                    """)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .defaultTools(tools)
                .build();
    }

    /**
     * Procesuje wiadomość od użytkownika w ramach konkretnej konwersacji (np. kanału/wątku na Discordzie).
     * Izolacja historii per konwersacja odbywa się poprzez parametr ChatMemory.CONVERSATION_ID
     * przekazywany do zarejestrowanego domyślnie MessageChatMemoryAdvisor.
     *
     * @param conversationId unikalny identyfikator wątku konwersacyjnego (np. ID kanału Discord)
     * @param message treść wiadomości użytkownika
     * @return odpowiedź wygenerowana przez model LLM
     */
    public String processMessage(String conversationId, String message) {
        log.info("Przetwarzanie wiadomości dla sesji {}: {}", conversationId, message);

        try {
            return this.chatClient.prompt()
                    .user(message)
                    .advisors(advisorSpec -> advisorSpec.param(ChatMemory.CONVERSATION_ID, conversationId))
                    .call()
                    .content();
        } catch (Exception e) {
            log.error("Błąd podczas komunikacji z modelem LLM dla sesji {}", conversationId, e);
            return "Przepraszam, napotkałem problem podczas przetwarzania Twojego pytania: " + e.getMessage();
        }
    }
}
