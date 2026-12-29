package net.patrykdobrowolski.igor.config;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DiscordMessagingPropertiesTest {

    @Test
    void shouldUseEmptyMapWhenChannelsAreNull() {
        assertThat(new DiscordMessagingProperties(null).channels()).isEmpty();
    }

    @Test
    void shouldNormalizeNamesAndTrimIds() {
        DiscordMessagingProperties properties = new DiscordMessagingProperties(Map.of("  Domowy ", " 123 "));

        assertThat(properties.channels()).containsExactly(Map.entry("domowy", "123"));
    }

    @Test
    void shouldSkipEntriesWithBlankNameOrBlankId() {
        Map<String, String> raw = new HashMap<>();
        raw.put("ok", "1");
        raw.put("  ", "2");
        raw.put("empty-id", "");
        raw.put("blank-id", "   ");
        raw.put("null-id", null);
        raw.put(null, "3");

        DiscordMessagingProperties properties = new DiscordMessagingProperties(raw);

        assertThat(properties.channels()).containsExactly(Map.entry("ok", "1"));
    }

    @Test
    void shouldAcceptDuplicatesAfterNormalizationWhenIdsAreTheSame() {
        DiscordMessagingProperties properties = new DiscordMessagingProperties(Map.of("Domowy", "123", "domowy", "123"));

        assertThat(properties.channels()).containsExactly(Map.entry("domowy", "123"));
    }

    @Test
    void shouldFailWithReadableMessageWhenDuplicatesHaveDifferentIds() {
        Map<String, String> raw = Map.of("Domowy", "123", "domowy", "456");

        assertThatThrownBy(() -> new DiscordMessagingProperties(raw))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("domowy")
                .hasMessageContaining("123")
                .hasMessageContaining("456");
    }

    @Test
    void shouldExposeImmutableMap() {
        DiscordMessagingProperties properties = new DiscordMessagingProperties(Map.of("a", "1"));

        assertThatThrownBy(() -> properties.channels().put("b", "2"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void shouldNotBeAffectedByLaterChangesOfSourceMap() {
        Map<String, String> raw = new HashMap<>(Map.of("a", "1"));

        DiscordMessagingProperties properties = new DiscordMessagingProperties(raw);
        raw.put("b", "2");

        assertThat(properties.channels()).containsOnlyKeys("a");
    }
}
