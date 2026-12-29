package net.patrykdobrowolski.igor.adapter.discord;

import net.patrykdobrowolski.igor.model.AppUser;
import net.patrykdobrowolski.igor.model.ExternalUserMapping;
import net.patrykdobrowolski.igor.model.ExternalUserSource;
import net.patrykdobrowolski.igor.model.Role;
import net.patrykdobrowolski.igor.port.DiscordRecipientResolver.RecipientResolution;
import net.patrykdobrowolski.igor.port.DiscordRecipientResolver.RecipientResolution.Status;
import net.patrykdobrowolski.igor.port.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class DiscordRecipientResolverImplTest {

    @Mock
    private UserRepository userRepository;

    private DiscordRecipientResolverImpl resolver;

    @BeforeEach
    void setUp() {
        resolver = new DiscordRecipientResolverImpl(userRepository);
    }

    private void givenMappings(ExternalUserMapping... mappings) {
        lenient().when(userRepository.findAllByUserSource(ExternalUserSource.DISCORD)).thenReturn(List.of(mappings));
    }

    private static ExternalUserMapping mapping(String name, String discordId) {
        return new ExternalUserMapping(1L, ExternalUserSource.DISCORD, discordId,
                new AppUser(UUID.randomUUID(), name, Role.HOUSEHOLD_MEMBER));
    }

    @Test
    void shouldResolveRecipientIgnoringCaseAndWhitespace() {
        givenMappings(mapping("Ania", "222"), mapping("Patryk", "111"));

        RecipientResolution resolution = resolver.resolve("  aNiA ");

        assertThat(resolution.status()).isEqualTo(Status.FOUND);
        assertThat(resolution.discordUserId()).isEqualTo("222");
    }

    @Test
    void shouldReturnNotFoundForUnknownRecipient() {
        givenMappings(mapping("Ania", "222"));

        RecipientResolution resolution = resolver.resolve("Zenon");

        assertThat(resolution.status()).isEqualTo(Status.NOT_FOUND);
        assertThat(resolution.discordUserId()).isNull();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldReturnNotFoundForBlankRecipient(String name) {
        givenMappings(mapping("Ania", "222"));

        assertThat(resolver.resolve(name).status()).isEqualTo(Status.NOT_FOUND);
    }

    @Test
    void shouldReturnAmbiguousWhenNameMatchesDifferentDiscordAccounts() {
        givenMappings(mapping("Ania", "222"), mapping("ania", "333"));

        RecipientResolution resolution = resolver.resolve("Ania");

        assertThat(resolution.status()).isEqualTo(Status.AMBIGUOUS);
        assertThat(resolution.discordUserId()).isNull();
    }

    @Test
    void shouldResolveWhenSameDiscordAccountIsMappedTwice() {
        givenMappings(mapping("Ania", "222"), mapping("Ania", "222"));

        RecipientResolution resolution = resolver.resolve("Ania");

        assertThat(resolution.status()).isEqualTo(Status.FOUND);
        assertThat(resolution.discordUserId()).isEqualTo("222");
    }

    @Test
    void shouldIgnoreMappingsWithBlankNameOrBlankExternalId() {
        givenMappings(mapping("  ", "444"), mapping("Bartek", "  "), mapping("Ania", "222"));

        assertThat(resolver.listRecipientNames()).containsExactly("Ania");
        assertThat(resolver.resolve("Bartek").status()).isEqualTo(Status.NOT_FOUND);
    }

    @Test
    void shouldListUniqueNamesSortedIgnoringCase() {
        givenMappings(mapping("patryk", "111"), mapping("Ania", "222"), mapping("Ania", "333"), mapping("Bartek", "444"));

        assertThat(resolver.listRecipientNames()).containsExactly("Ania", "Bartek", "patryk");
    }

    @Test
    void shouldReturnEmptyListWhenThereAreNoMappings() {
        givenMappings();

        assertThat(resolver.listRecipientNames()).isEmpty();
    }
}
