package net.patrykdobrowolski.igor.memory;

import net.patrykdobrowolski.igor.memory.dto.MemoryCandidate;
import net.patrykdobrowolski.igor.memory.dto.ReconciliationDecision;
import net.patrykdobrowolski.igor.model.ScoredMemory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class MemoryReconciler {

    private final ChatClient extractorChatClient;
    private final MemoryPromptFormatter promptFormatter;
    private final Resource systemPrompt;

    public MemoryReconciler(
            @Qualifier("memoryExtractorChatClient") ChatClient extractorChatClient,
            MemoryPromptFormatter promptFormatter,
            @Value("classpath:prompts/memory-reconciliation-system.txt") Resource systemPrompt
    ) {
        this.extractorChatClient = extractorChatClient;
        this.promptFormatter = promptFormatter;
        this.systemPrompt = systemPrompt;
    }

    public ReconciliationDecision reconcile(MemoryCandidate candidate, List<ScoredMemory> neighbors) {
        String userPrompt = promptFormatter.formatReconciliationPrompt(candidate, neighbors);

        return extractorChatClient.prompt()
                .system(systemPrompt)
                .user(userPrompt)
                .call()
                .entity(ReconciliationDecision.class);
    }
}