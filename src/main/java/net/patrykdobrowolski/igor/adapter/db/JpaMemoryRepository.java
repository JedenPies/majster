package net.patrykdobrowolski.igor.adapter.db;

import lombok.RequiredArgsConstructor;
import net.patrykdobrowolski.igor.adapter.db.entity.MemoryEntity;
import net.patrykdobrowolski.igor.adapter.db.repository.MemoryJpaRepository;
import net.patrykdobrowolski.igor.model.Memory;
import net.patrykdobrowolski.igor.model.MemoryScope;
import net.patrykdobrowolski.igor.model.MemoryStatus;
import net.patrykdobrowolski.igor.model.ScoredMemory;
import net.patrykdobrowolski.igor.port.MemoryRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class JpaMemoryRepository implements MemoryRepository {

    private final MemoryJpaRepository jpaRepository;

    @Override
    @Transactional
    public Memory save(Memory memory, float[] embedding) {
        MemoryEntity saved = jpaRepository.save(toEntity(memory, embedding));
        return toDomain(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Memory> findById(UUID id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Memory> findCoreMemories(UUID userId, int limit) {
        return jpaRepository.findCoreMemories(
                        userId,
                        MemoryStatus.ACTIVE,
                        MemoryScope.HOUSEHOLD,
                        PageRequest.ofSize(limit)
                ).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ScoredMemory> searchSimilar(UUID userId, float[] queryEmbedding, double maxDistance, int limit) {
        return jpaRepository.searchSimilar(
                        userId,
                        queryEmbedding,
                        maxDistance,
                        MemoryStatus.ACTIVE,
                        MemoryScope.HOUSEHOLD,
                        PageRequest.ofSize(limit)
                ).stream()
                .map(hit -> new ScoredMemory(toDomain(hit.getMemory()), 1.0 - hit.getDistance()))
                .toList();
    }

    @Override
    @Transactional
    public boolean update(UUID id, String subject, String content, float[] embedding, boolean isCore, Instant expiresAt) {
        return jpaRepository.findById(id)
                .filter(entity -> entity.getStatus() == MemoryStatus.ACTIVE)
                .map(entity -> {
                    entity.setSubject(subject);
                    entity.setContent(content);
                    entity.setEmbedding(embedding);
                    entity.setCore(isCore);
                    entity.setExpiresAt(expiresAt);
                    entity.setUpdatedAt(Instant.now());
                    return true;
                })
                .orElse(false);
    }

    @Override
    @Transactional
    public boolean markSuperseded(UUID oldMemoryId, UUID newMemoryId) {
        return jpaRepository.findById(oldMemoryId)
                .filter(entity -> entity.getStatus() == MemoryStatus.ACTIVE)
                .map(entity -> {
                    entity.setStatus(MemoryStatus.SUPERSEDED);
                    entity.setSupersededBy(newMemoryId);
                    entity.setUpdatedAt(Instant.now());
                    return true;
                })
                .orElse(false);
    }

    @Override
    @Transactional
    public boolean deleteById(UUID id) {
        if (!jpaRepository.existsById(id)) {
            return false;
        }
        jpaRepository.deleteById(id);
        return true;
    }

    private MemoryEntity toEntity(Memory memory, float[] embedding) {
        return MemoryEntity.builder()
                .id(memory.id())
                .scope(memory.scope())
                .ownerUserId(memory.ownerUserId())
                .subject(memory.subject())
                .content(memory.content())
                .embedding(embedding)
                .core(memory.isCore())
                .status(memory.status())
                .supersededBy(memory.supersededBy())
                .expiresAt(memory.expiresAt())
                .createdAt(memory.createdAt())
                .updatedAt(memory.updatedAt())
                .build();
    }

    private Memory toDomain(MemoryEntity entity) {
        return new Memory(
                entity.getId(),
                entity.getScope(),
                entity.getOwnerUserId(),
                entity.getSubject(),
                entity.getContent(),
                entity.isCore(),
                entity.getStatus(),
                entity.getSupersededBy(),
                entity.getExpiresAt(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}