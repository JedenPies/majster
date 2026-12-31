package net.patrykdobrowolski.igor.model;

import java.time.Instant;
import java.util.UUID;

public record Memory(
        UUID id,
        MemoryScope scope,
        UUID ownerUserId,
        String subject,
        String content,
        boolean isCore,
        MemoryStatus status,
        UUID supersededBy,
        Instant expiresAt,
        Instant createdAt,
        Instant updatedAt
) {
}