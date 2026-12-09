package net.patrykdobrowolski.igor.adapter.db;

import lombok.extern.slf4j.Slf4j;
import net.patrykdobrowolski.igor.model.AppUser;
import net.patrykdobrowolski.igor.model.ExternalUserSource;
import net.patrykdobrowolski.igor.model.Role;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Przy starcie aplikacji dodaje do bazy domyślnych użytkowników, których jeszcze w niej nie ma,
 * oraz domyślne powiązania zewnętrznych identyfikatorów (np. Discord ID) z użytkownikami.
 * Istniejące rekordy nie są modyfikowane, więc ręczne zmiany w bazie są zachowane.
 */
@Slf4j
@Component
public class UserSeeder implements ApplicationRunner {

    private static final List<AppUser> DEFAULT_USERS = List.of(
            new AppUser(UUID.fromString("11111111-1111-1111-1111-111111111111"), "Patryk", Role.ADMIN),
            new AppUser(UUID.fromString("22222222-2222-2222-2222-222222222222"), "Ania", Role.HOUSEHOLD_MEMBER),
            new AppUser(UUID.fromString("00000000-0000-0000-0000-000000000000"), "Everybody", Role.HOUSEHOLD_MEMBER)
    );

    // Domyślne powiązania zewnętrznych identyfikatorów (Discord ID) z użytkownikami aplikacji.
    private static final Map<String, UUID> DEFAULT_DISCORD_IDENTITIES = Map.of(
            "420289804908101642", UUID.fromString("11111111-1111-1111-1111-111111111111")
    );

    private final AppUserJpaRepository repository;
    private final ExternalUserMappingJpaRepository externalUserMappingRepository;

    public UserSeeder(AppUserJpaRepository repository, ExternalUserMappingJpaRepository externalUserMappingRepository) {
        this.repository = repository;
        this.externalUserMappingRepository = externalUserMappingRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        seedUsers();
        seedDiscordIdentities();
    }

    private void seedUsers() {
        List<AppUserEntity> missing = DEFAULT_USERS.stream()
                .filter(user -> !repository.existsById(user.uuid()))
                .map(AppUserEntity::fromDomain)
                .toList();

        if (missing.isEmpty()) {
            log.debug("Seeder użytkowników: nic do dodania");
            return;
        }

        repository.saveAll(missing);
        log.info("Seeder użytkowników: dodano {} użytkowników", missing.size());
    }

    private void seedDiscordIdentities() {
        List<ExternalUserMappingEntity> missing = DEFAULT_DISCORD_IDENTITIES.entrySet().stream()
                .filter(entry -> externalUserMappingRepository
                        .findByUserSourceAndExternalId(ExternalUserSource.DISCORD, entry.getKey())
                        .isEmpty())
                .map(entry -> {
                    AppUserEntity appUser = repository.findById(entry.getValue())
                            .orElseThrow(() -> new IllegalStateException(
                                    "Nie znaleziono użytkownika o id " + entry.getValue() + " dla powiązania Discord"));
                    return ExternalUserMappingEntity.of(ExternalUserSource.DISCORD, entry.getKey(), appUser);
                })
                .toList();

        if (missing.isEmpty()) {
            log.debug("Seeder powiązań Discord: nic do dodania");
            return;
        }

        externalUserMappingRepository.saveAll(missing);
        log.info("Seeder powiązań Discord: dodano {} powiązań", missing.size());
    }
}

