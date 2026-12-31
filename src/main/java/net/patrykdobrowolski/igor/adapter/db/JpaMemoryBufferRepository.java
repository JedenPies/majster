package net.patrykdobrowolski.igor.adapter.db;

import lombok.RequiredArgsConstructor;
import net.patrykdobrowolski.igor.adapter.db.entity.MemoryExtractionBufferEntity;
import net.patrykdobrowolski.igor.adapter.db.repository.MemoryExtractionBufferJpaRepository;
import net.patrykdobrowolski.igor.model.ConversationTurn;
import net.patrykdobrowolski.igor.port.MemoryBufferRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class JpaMemoryBufferRepository implements MemoryBufferRepository {

    private final MemoryExtractionBufferJpaRepository jpaRepository;

    @Override
    @Transactional
    public void save(ConversationTurn turn) {
        jpaRepository.save(toEntity(turn));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ConversationTurn> findUnprocessed(String conversationId) {
        return jpaRepository.findByConversationIdAndProcessedFalseOrderByOccurredAtAsc(conversationId)
                .stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ConversationTurn> findRecentProcessed(String conversationId, int limit) {
        if (limit <= 0) {
            return List.of();
        }
        return jpaRepository.findByConversationIdAndProcessedTrueOrderByOccurredAtDesc(
                        conversationId, PageRequest.of(0, limit))
                .stream()
                .map(this::toDomain)
                .toList()
                .reversed();
    }

    @Override
    @Transactional
    public void markProcessed(Collection<UUID> turnIds) {
        if (turnIds == null || turnIds.isEmpty()) {
            return;
        }
        jpaRepository.markProcessedByIds(turnIds);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasUnprocessed(String conversationId) {
        return jpaRepository.existsByConversationIdAndProcessedFalse(conversationId);
    }

    @Override
    @Transactional
    public int deleteProcessedOlderThan(Instant cutoff) {
        return jpaRepository.deleteProcessedOlderThan(cutoff);
    }

    private MemoryExtractionBufferEntity toEntity(ConversationTurn t) {
        return new MemoryExtractionBufferEntity(
                t.id(),
                t.conversationId(),
                t.userId(),
                t.speakerName(),
                t.userMessage(),
                t.assistantMessage(),
                t.occurredAt(),
                t.processed()
        );
    }

    private ConversationTurn toDomain(MemoryExtractionBufferEntity e) {
        return new ConversationTurn(
                e.getId(),
                e.getConversationId(),
                e.getUserId(),
                e.getSpeakerName(),
                e.getUserMessage(),
                e.getAssistantMessage(),
                e.getOccurredAt(),
                e.isProcessed()
        );
    }
}