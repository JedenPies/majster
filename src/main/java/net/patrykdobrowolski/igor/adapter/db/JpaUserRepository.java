package net.patrykdobrowolski.igor.adapter.db;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import net.patrykdobrowolski.igor.adapter.db.entity.AppUserEntity;
import net.patrykdobrowolski.igor.adapter.db.entity.ExternalUserMappingEntity;
import net.patrykdobrowolski.igor.adapter.db.repository.AppUserJpaRepository;
import net.patrykdobrowolski.igor.adapter.db.repository.ExternalUserMappingJpaRepository;
import net.patrykdobrowolski.igor.model.AppUser;
import net.patrykdobrowolski.igor.model.ExternalUserMapping;
import net.patrykdobrowolski.igor.model.ExternalUserSource;
import net.patrykdobrowolski.igor.port.UserRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class JpaUserRepository implements UserRepository {

    private final AppUserJpaRepository jpaRepository;
    private final ExternalUserMappingJpaRepository externalUserMappingJpaRepository;

    @Override
    @Transactional
    public Optional<AppUser> findById(UUID userId) {
        return userId == null
                ? Optional.empty()
                : jpaRepository.findById(userId).map(AppUserEntity::toDomain);
    }

    @Override
    @Transactional
    public Optional<AppUser> findByExternalId(ExternalUserSource userSource, String externalId) {
        return userSource == null || externalId == null || externalId.isBlank()
                ? Optional.empty()
                : externalUserMappingJpaRepository.findByUserSourceAndExternalId(userSource, externalId)
                    .map(ExternalUserMappingEntity::toDomain)
                    .map(ExternalUserMapping::appUser);
    }

    @Override
    @Transactional
    public List<ExternalUserMapping> findAllByUserSource(ExternalUserSource userSource) {
        return userSource == null
                ? List.of()
                : externalUserMappingJpaRepository.findAllByUserSourceWithUser(userSource).stream()
                    .map(ExternalUserMappingEntity::toDomain)
                    .toList();
    }
}
