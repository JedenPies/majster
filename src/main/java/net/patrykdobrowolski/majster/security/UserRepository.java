package net.patrykdobrowolski.majster.security;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository {

    Optional<AppUser> findById(UUID userId);
    Optional<AppUser> findByDiscordUserId(String discordUserId);
}
