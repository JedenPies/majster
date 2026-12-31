package net.patrykdobrowolski.igor.memory;

import lombok.RequiredArgsConstructor;
import net.patrykdobrowolski.igor.config.MemoryExtractionProperties;
import net.patrykdobrowolski.igor.model.ConversationTurn;
import net.patrykdobrowolski.igor.model.ExtractionContext;
import net.patrykdobrowolski.igor.model.Memory;
import net.patrykdobrowolski.igor.port.ExtractionContextProvider;
import net.patrykdobrowolski.igor.port.MemoryBufferRepository;
import net.patrykdobrowolski.igor.port.MemoryRepository;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class FixedWindowExtractionContextProvider implements ExtractionContextProvider {

    private final MemoryBufferRepository bufferRepository;
    private final MemoryRepository memoryRepository;
    private final MemoryExtractionProperties props;

    @Override
    public ExtractionContext loadContext(String conversationId, Collection<UUID> participantUserIds) {
        List<ConversationTurn> recentTurns = bufferRepository.findRecentProcessed(
                conversationId, props.contextWindowTurns()
        );

        Map<UUID, Memory> deduplicatedCore = new LinkedHashMap<>();
        for (UUID userId : participantUserIds) {
            for (Memory memory : memoryRepository.findCoreMemories(userId, props.coreMemoryLimit())) {
                deduplicatedCore.putIfAbsent(memory.id(), memory);
            }
        }

        return new ExtractionContext(recentTurns, List.copyOf(deduplicatedCore.values()));
    }
}