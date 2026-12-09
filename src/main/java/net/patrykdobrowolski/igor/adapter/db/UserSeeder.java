package net.patrykdobrowolski.igor.adapter.db;

import lombok.extern.slf4j.Slf4j;
import net.patrykdobrowolski.igor.model.AppUser;
import net.patrykdobrowolski.igor.model.Role;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Przy starcie aplikacji dodaje do bazy domyślnych użytkowników, których jeszcze w niej nie ma.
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

    private final AppUserJpaRepository repository;

    public UserSeeder(AppUserJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(ApplicationArguments args) {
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
}
