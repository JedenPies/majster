package net.patrykdobrowolski.igor.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Token API przypisany do lokalnego użytkownika aplikacji.
 * Nie zawiera surowej wartości tokena - wyłącznie jego skrót i jawny prefiks.
 */
public record ApiToken(
        UUID id,
        String name,
        AppUser user,
        String tokenPrefix,
        String tokenHash,
        Instant createdAt,
        Instant expiresAt,
        Instant lastUsedAt,
        Instant revokedAt
) {

    public boolean isRevoked() {
        return revokedAt != null;
    }

    public boolean isExpired(Instant now) {
        return expiresAt != null && !expiresAt.isAfter(now);
    }

    public boolean isActive(Instant now) {
        return !isRevoked() && !isExpired(now);
    }
}
