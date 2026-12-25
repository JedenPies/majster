package net.patrykdobrowolski.igor.adapter.db.repository;

import net.patrykdobrowolski.igor.adapter.db.entity.ApiTokenEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ApiTokenJpaRepository extends JpaRepository<ApiTokenEntity, UUID> {

    @Query("select t from ApiTokenEntity t join fetch t.user where t.tokenHash = :tokenHash")
    Optional<ApiTokenEntity> findByTokenHash(@Param("tokenHash") String tokenHash);
}
