package net.patrykdobrowolski.igor.adapter.db.repository;

import net.patrykdobrowolski.igor.adapter.db.entity.AppUserEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AppUserJpaRepository extends JpaRepository<AppUserEntity, UUID> {
}
