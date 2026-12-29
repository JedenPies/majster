package net.patrykdobrowolski.igor.port;

import net.patrykdobrowolski.igor.model.AppUser;
import net.patrykdobrowolski.igor.model.ExternalUserMapping;
import net.patrykdobrowolski.igor.model.ExternalUserSource;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository {

    Optional<AppUser> findById(UUID userId);
    Optional<AppUser> findByExternalId(ExternalUserSource userSource, String externalId);

    List<ExternalUserMapping> findAllByUserSource(ExternalUserSource userSource);
}
