package net.patrykdobrowolski.igor.adapter.db;

import net.patrykdobrowolski.igor.model.AppUser;
import net.patrykdobrowolski.igor.port.UserRepository;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
public class JpaUserRepository implements UserRepository {

    private final AppUserJpaRepository jpaRepository;

    // Tymczasowo: powiązanie Discord ID -> użytkownik pozostaje w konfiguracji (docelowo osobna tabela).
    private final Map<String, UUID> discordIdentities;

    public JpaUserRepository(AppUserJpaRepository jpaRepository, UserSecurityProperties properties) {
        this.jpaRepository = jpaRepository;
        this.discordIdentities = properties.discordIdentities().entrySet().stream()
                .filter(entry -> entry.getKey() != null && !entry.getKey().isBlank())
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    @Override
    public Optional<AppUser> findById(UUID userId) {
        if (userId == null) {
            return Optional.empty();
        }
        return jpaRepository.findById(userId).map(AppUserEntity::toDomain);
    }

    @Override
    public Optional<AppUser> findByDiscordUserId(String discordUserId) {
        if (discordUserId == null || discordUserId.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(discordIdentities.get(discordUserId))
                .flatMap(this::findById);
    }
}
