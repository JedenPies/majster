package net.patrykdobrowolski.igor.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Konfiguracja kanałów Discorda, na które Igor może wysyłać wiadomości
 * (nazwa kanału -> ID kanału). Nazwy są normalizowane (trim + małe litery),
 * a wpisy z pustą nazwą lub pustym ID są pomijane.
 */
@ConfigurationProperties(prefix = "igor.discord.messaging")
public record DiscordMessagingProperties(
        Map<String, String> channels
) {
    public DiscordMessagingProperties {
        Map<String, String> normalized = new LinkedHashMap<>();
        if (channels != null) {
            channels.forEach((name, id) -> {
                if (name == null || name.isBlank() || id == null || id.isBlank()) {
                    return;
                }
                String key = name.trim().toLowerCase(Locale.ROOT);
                String value = id.trim();
                String previous = normalized.putIfAbsent(key, value);
                if (previous != null && !previous.equals(value)) {
                    throw new IllegalArgumentException(
                            "igor.discord.messaging.channels: kanał '" + key + "' zdefiniowano wielokrotnie z różnymi ID ("
                                    + previous + ", " + value + ")");
                }
            });
        }
        channels = Map.copyOf(normalized);
    }
}
