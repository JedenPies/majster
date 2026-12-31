package net.patrykdobrowolski.igor.adapter.db.repository;

import net.patrykdobrowolski.igor.adapter.db.entity.MemoryExtractionBufferEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface MemoryExtractionBufferJpaRepository extends JpaRepository<MemoryExtractionBufferEntity, UUID> {

    List<MemoryExtractionBufferEntity> findByConversationIdAndProcessedFalseOrderByOccurredAtAsc(String conversationId);
    List<MemoryExtractionBufferEntity> findByConversationIdAndProcessedTrueOrderByOccurredAtDesc(String conversationId, Pageable pageable);
    boolean existsByConversationIdAndProcessedFalse(String conversationId);

    @Modifying
    @Query("UPDATE MemoryExtractionBufferEntity e SET e.processed = true WHERE e.id IN :ids")
    void markProcessedByIds(@Param("ids") Collection<UUID> ids);

    @Modifying
    @Query("DELETE FROM MemoryExtractionBufferEntity e WHERE e.processed = true AND e.occurredAt < :cutoff")
    int deleteProcessedOlderThan(@Param("cutoff") Instant cutoff);
}