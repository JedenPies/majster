package net.patrykdobrowolski.igor.adapter.db;

import jakarta.transaction.Transactional;
import net.patrykdobrowolski.igor.model.AppUser;
import net.patrykdobrowolski.igor.model.ExternalUserMapping;
import net.patrykdobrowolski.igor.model.ExternalUserSource;
import net.patrykdobrowolski.igor.port.UserRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public class JpaUserRepository implements UserRepository {

    private final AppUserJpaRepository jpaRepository;
    private final ExternalUserMappingJpaRepository externalUserMappingJpaRepository;

    public JpaUserRepository(AppUserJpaRepository jpaRepository,
                              ExternalUserMappingJpaRepository externalUserMappingJpaRepository) {
        this.jpaRepository = jpaRepository;
        this.externalUserMappingJpaRepository = externalUserMappingJpaRepository;
    }

    @Override
    @Transactional
    public Optional<AppUser> findById(UUID userId) {
        if (userId == null) {
            return Optional.empty();
        }
        return jpaRepository.findById(userId).map(AppUserEntity::toDomain);
    }

    @Override
    @Transactional
    public Optional<AppUser> findByExternalId(ExternalUserSource userSource, String externalId) {
        if (userSource == null || externalId == null || externalId.isBlank()) {
            return Optional.empty();
        }
        return externalUserMappingJpaRepository.findByUserSourceAndExternalId(userSource, externalId)
                .map(ExternalUserMappingEntity::toDomain)
                .map(ExternalUserMapping::appUser);
    }
}

