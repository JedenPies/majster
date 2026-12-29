package net.patrykdobrowolski.igor.adapter.db.repository;

import net.patrykdobrowolski.igor.adapter.db.entity.ExternalUserMappingEntity;
import net.patrykdobrowolski.igor.model.ExternalUserSource;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ExternalUserMappingJpaRepository extends JpaRepository<ExternalUserMappingEntity, Long> {

    Optional<ExternalUserMappingEntity> findByUserSourceAndExternalId(ExternalUserSource userSource, String externalId);

    /** Jedno zapytanie z dociągniętym użytkownikiem aplikacji (bez problemu N+1). */
    @Query("select m from ExternalUserMappingEntity m join fetch m.appUser where m.userSource = :userSource")
    List<ExternalUserMappingEntity> findAllByUserSourceWithUser(@Param("userSource") ExternalUserSource userSource);
}
