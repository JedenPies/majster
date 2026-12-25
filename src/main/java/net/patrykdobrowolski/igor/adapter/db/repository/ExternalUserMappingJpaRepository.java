package net.patrykdobrowolski.igor.adapter.db.repository;

import net.patrykdobrowolski.igor.adapter.db.entity.ExternalUserMappingEntity;
import net.patrykdobrowolski.igor.model.ExternalUserSource;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ExternalUserMappingJpaRepository extends JpaRepository<ExternalUserMappingEntity, Long> {

    Optional<ExternalUserMappingEntity> findByUserSourceAndExternalId(ExternalUserSource userSource, String externalId);
}
