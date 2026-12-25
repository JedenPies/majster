package net.patrykdobrowolski.igor.port;

import net.patrykdobrowolski.igor.model.ApiToken;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface ApiTokenRepository {

    Optional<ApiToken> findByTokenHash(String tokenHash);

    void markUsed(UUID tokenId, Instant usedAt);
}
