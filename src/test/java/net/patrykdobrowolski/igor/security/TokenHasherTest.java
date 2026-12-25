package net.patrykdobrowolski.igor.security;

import net.patrykdobrowolski.igor.adapter.security.TokenHasher;
import net.patrykdobrowolski.igor.adapter.security.TokenSecurityProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TokenHasherTest {

    private static final String PEPPER = "unit-test-pepper";

    private TokenHasher tokenHasher;

    @BeforeEach
    void setUp() {
        tokenHasher = new TokenHasher(new TokenSecurityProperties(PEPPER));
    }

    @Nested
    class Hash {

        @Test
        void shouldReturn64CharacterHexString() {
            String hash = tokenHasher.hash("my-raw-token");

            assertThat(hash)
                    .hasSize(64)
                    .matches("[0-9a-f]{64}");
        }

        @Test
        void shouldBeDeterministicForSamePepperAndToken() {
            String hash1 = tokenHasher.hash("my-raw-token");
            String hash2 = tokenHasher.hash("my-raw-token");

            assertThat(hash1).isEqualTo(hash2);
        }

        @Test
        void shouldProduceDifferentHashesForDifferentTokens() {
            String hash1 = tokenHasher.hash("token-a");
            String hash2 = tokenHasher.hash("token-b");

            assertThat(hash1).isNotEqualTo(hash2);
        }

        @Test
        void shouldProduceDifferentHashesForDifferentPeppers() {
            TokenHasher otherHasher = new TokenHasher(new TokenSecurityProperties("other-pepper"));

            String hash1 = tokenHasher.hash("my-raw-token");
            String hash2 = otherHasher.hash("my-raw-token");

            assertThat(hash1).isNotEqualTo(hash2);
        }

        @ParameterizedTest
        @NullSource
        @ValueSource(strings = {"", "   "})
        void shouldThrowForNullOrBlankToken(String rawToken) {
            assertThatThrownBy(() -> tokenHasher.hash(rawToken))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Raw token must not be null or blank");
        }
    }

    @Nested
    class Matches {

        @Test
        void shouldReturnTrueWhenTokenMatchesItsOwnHash() {
            String rawToken = "my-raw-token";
            String expectedHash = tokenHasher.hash(rawToken);

            assertThat(tokenHasher.matches(rawToken, expectedHash)).isTrue();
        }

        @Test
        void shouldReturnFalseWhenTokenDoesNotMatchHash() {
            String expectedHash = tokenHasher.hash("another-token");

            assertThat(tokenHasher.matches("my-raw-token", expectedHash)).isFalse();
        }

        @Test
        void shouldReturnTrueIgnoringHashCase() {
            String rawToken = "my-raw-token";
            String expectedHash = tokenHasher.hash(rawToken).toUpperCase();

            assertThat(tokenHasher.matches(rawToken, expectedHash)).isTrue();
        }

        @ParameterizedTest
        @NullSource
        @ValueSource(strings = {"", "   "})
        void shouldReturnFalseForNullOrBlankRawToken(String rawToken) {
            String expectedHash = tokenHasher.hash("my-raw-token");

            assertThat(tokenHasher.matches(rawToken, expectedHash)).isFalse();
        }

        @ParameterizedTest
        @NullSource
        @ValueSource(strings = {"", "   "})
        void shouldReturnFalseForNullOrBlankExpectedHash(String expectedHash) {
            assertThat(tokenHasher.matches("my-raw-token", expectedHash)).isFalse();
        }
    }

    @Nested
    class ExtractPrefix {

        @Test
        void shouldReturnDefaultTwelveCharacterPrefixWhenTokenIsLongEnough() {
            String prefix = tokenHasher.extractPrefix("abcdefghijklmnopqrstuvwxyz");

            assertThat(prefix).isEqualTo("abcdefghijkl");
        }

        @Test
        void shouldReturnWholeTokenWhenShorterThanDefaultPrefixLength() {
            String prefix = tokenHasher.extractPrefix("short");

            assertThat(prefix).isEqualTo("short");
        }

        @Test
        void shouldReturnExplicitLengthPrefixWhenShorterThanToken() {
            String prefix = tokenHasher.extractPrefix("abcdefghij", 4);

            assertThat(prefix).isEqualTo("abcd");
        }

        @Test
        void shouldClampExplicitLengthToTokenLengthWhenTooLong() {
            String prefix = tokenHasher.extractPrefix("abc", 10);

            assertThat(prefix).isEqualTo("abc");
        }

        @Test
        void shouldClampExplicitLengthToAtLeastOne() {
            String prefix = tokenHasher.extractPrefix("abc", 0);

            assertThat(prefix).isEqualTo("a");
        }


        @Test
        void generateFirstToken() {
            String token = "igr_live_d0daf8f036a5205d099bf071fdcaa7c7679eee0b289cfbded0716c3d8f773280";
            String prefix = tokenHasher.extractPrefix(token);
            String hash = tokenHasher.hash(token);

            System.out.println("RAW_TOKEN (zapisz w menedżerze haseł / env): " + token);
            System.out.println("INITIAL_ADMIN_TOKEN_PREFIX: " + prefix);
            System.out.println("INITIAL_ADMIN_TOKEN_HASH: " + hash);
        }

        @ParameterizedTest
        @NullSource
        @ValueSource(strings = {"", "   "})
        void shouldThrowForNullOrBlankTokenWithDefaultLength(String rawToken) {
            assertThatThrownBy(() -> tokenHasher.extractPrefix(rawToken))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Raw token must not be null or blank");
        }

        @ParameterizedTest
        @NullSource
        @ValueSource(strings = {"", "   "})
        void shouldThrowForNullOrBlankTokenWithExplicitLength(String rawToken) {
            assertThatThrownBy(() -> tokenHasher.extractPrefix(rawToken, 5))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Raw token must not be null or blank");
        }
    }
}
