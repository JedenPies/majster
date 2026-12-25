package net.patrykdobrowolski.igor.adapter.db;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import net.patrykdobrowolski.igor.adapter.db.entity.ApiTokenEntity;
import net.patrykdobrowolski.igor.adapter.db.repository.ApiTokenJpaRepository;
import net.patrykdobrowolski.igor.model.ApiToken;
import net.patrykdobrowolski.igor.port.ApiTokenRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class JpaApiTokenRepository implements ApiTokenRepository {

    private final ApiTokenJpaRepository jpaRepository;

    @Override
    @Transactional
    public Optional<ApiToken> findByTokenHash(String tokenHash) {
        return tokenHash == null || tokenHash.isBlank()
                ? Optional.empty()
                : jpaRepository.findByTokenHash(tokenHash).map(ApiTokenEntity::toDomain);
    }

    @Override
    @Transactional
    public void markUsed(UUID tokenId, Instant usedAt) {
        if (tokenId == null || usedAt == null) {
            return;
        }
        jpaRepository.findById(tokenId).ifPresent(entity -> entity.markUsed(usedAt));
    }
}
