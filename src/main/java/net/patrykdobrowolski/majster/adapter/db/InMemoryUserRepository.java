package net.patrykdobrowolski.majster.adapter.db;

import net.patrykdobrowolski.majster.security.AppUser;
import net.patrykdobrowolski.majster.security.Role;
import net.patrykdobrowolski.majster.security.UserRepository;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
public class InMemoryUserRepository implements UserRepository {

    private static final UUID PATRYK_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID ANIA_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID EVERYBODY_ID = UUID.fromString("00000000-0000-0000-0000-000000000000");

    private static final Map<UUID, AppUser> USERS = Map.of(
            PATRYK_ID, new AppUser(PATRYK_ID, "Patryk", Role.ADMIN),
            ANIA_ID, new AppUser(ANIA_ID, "Ania", Role.HOUSEHOLD_MEMBER),
            EVERYBODY_ID, new AppUser(EVERYBODY_ID, "Everybody", Role.HOUSEHOLD_MEMBER)
    );

    private final Map<String, UUID> discordIdentities;

    public InMemoryUserRepository(UserSecurityProperties properties) {
        this.discordIdentities = properties.discordIdentities().entrySet().stream()
                .filter(entry -> entry.getKey() != null && !entry.getKey().isBlank())
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    @Override
    public Optional<AppUser> findById(UUID userId) {
        return Optional.ofNullable(USERS.get(userId));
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