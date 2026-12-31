package net.patrykdobrowolski.igor.port;

import net.patrykdobrowolski.igor.model.Memory;
import net.patrykdobrowolski.igor.model.ScoredMemory;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MemoryRepository {

    Memory save(Memory memory, float[] embedding);
    Optional<Memory> findById(UUID id);
    List<Memory> findCoreMemories(UUID userId, int limit);
    List<ScoredMemory> searchSimilar(UUID userId, float[] queryEmbedding, double maxDistance, int limit);
    boolean update(UUID id, String subject, String content, float[] embedding, boolean isCore, Instant expiresAt);
    boolean markSuperseded(UUID oldMemoryId, UUID newMemoryId);
    boolean deleteById(UUID id);
}