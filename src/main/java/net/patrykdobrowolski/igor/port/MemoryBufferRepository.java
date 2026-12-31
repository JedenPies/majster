package net.patrykdobrowolski.igor.port;

import net.patrykdobrowolski.igor.model.ConversationTurn;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface MemoryBufferRepository {

    void save(ConversationTurn turn);
    List<ConversationTurn> findUnprocessed(String conversationId);
    List<ConversationTurn> findRecentProcessed(String conversationId, int limit);
    void markProcessed(Collection<UUID> turnIds);
    boolean hasUnprocessed(String conversationId);
    int deleteProcessedOlderThan(Instant cutoff);
}