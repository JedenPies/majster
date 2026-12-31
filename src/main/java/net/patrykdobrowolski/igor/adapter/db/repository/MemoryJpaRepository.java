package net.patrykdobrowolski.igor.adapter.db.repository;

import net.patrykdobrowolski.igor.adapter.db.entity.MemoryEntity;
import net.patrykdobrowolski.igor.model.MemoryScope;
import net.patrykdobrowolski.igor.model.MemoryStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface MemoryJpaRepository extends JpaRepository<MemoryEntity, UUID> {

    interface MemoryDistanceHit {
        MemoryEntity getMemory();
        double getDistance();
    }

    @Query("""
            SELECT m
            FROM MemoryEntity m
            WHERE m.status = :status
              AND m.core = true
              AND (m.expiresAt IS NULL OR m.expiresAt > CURRENT_TIMESTAMP)
              AND (m.scope = :householdScope OR m.ownerUserId = :userId)
            ORDER BY m.updatedAt DESC
            """)
    List<MemoryEntity> findCoreMemories(
            @Param("userId") UUID userId,
            @Param("status") MemoryStatus status,
            @Param("householdScope") MemoryScope householdScope,
            Pageable pageable
    );

    @Query("""
            SELECT m AS memory, cosine_distance(m.embedding, :queryEmbedding) AS distance
            FROM MemoryEntity m
            WHERE m.status = :status
              AND (m.expiresAt IS NULL OR m.expiresAt > CURRENT_TIMESTAMP)
              AND (m.scope = :householdScope OR m.ownerUserId = :userId)
              AND cosine_distance(m.embedding, :queryEmbedding) <= :maxDistance
            ORDER BY cosine_distance(m.embedding, :queryEmbedding) ASC
            """)
    List<MemoryDistanceHit> searchSimilar(
            @Param("userId") UUID userId,
            @Param("queryEmbedding") float[] queryEmbedding,
            @Param("maxDistance") double maxDistance,
            @Param("status") MemoryStatus status,
            @Param("householdScope") MemoryScope householdScope,
            Pageable pageable
    );
}