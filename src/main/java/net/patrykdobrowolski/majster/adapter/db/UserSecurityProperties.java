package net.patrykdobrowolski.majster.adapter.db;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Map;
import java.util.UUID;

@ConfigurationProperties(prefix = "igor.security")
public record UserSecurityProperties(
        Map<String, UUID> discordIdentities
) {
    public UserSecurityProperties {
        discordIdentities = discordIdentities != null ? Map.copyOf(discordIdentities) : Map.of();
    }
}
