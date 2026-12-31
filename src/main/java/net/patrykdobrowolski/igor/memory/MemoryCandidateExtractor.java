package net.patrykdobrowolski.igor.memory;

import net.patrykdobrowolski.igor.memory.dto.CandidateExtractionResponse;
import net.patrykdobrowolski.igor.memory.dto.MemoryCandidate;
import net.patrykdobrowolski.igor.model.ConversationTurn;
import net.patrykdobrowolski.igor.model.ExtractionContext;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class MemoryCandidateExtractor {

    private final ChatClient extractorChatClient;
    private final MemoryPromptFormatter promptFormatter;
    private final Resource systemPrompt;

    public MemoryCandidateExtractor(
            @Qualifier("memoryExtractorChatClient") ChatClient extractorChatClient,
            MemoryPromptFormatter promptFormatter,
            @Value("classpath:prompts/memory-extraction-system.txt") Resource systemPrompt
    ) {
        this.extractorChatClient = extractorChatClient;
        this.promptFormatter = promptFormatter;
        this.systemPrompt = systemPrompt;
    }

    public List<MemoryCandidate> extract(ExtractionContext context, List<ConversationTurn> pendingTurns) {
        String userPrompt = promptFormatter.formatExtractionPrompt(context, pendingTurns);

        CandidateExtractionResponse response = extractorChatClient.prompt()
                .system(systemPrompt)
                .user(userPrompt)
                .call()
                .entity(CandidateExtractionResponse.class);

        return response != null && response.candidates() != null
                ? response.candidates()
                : List.of();
    }
}