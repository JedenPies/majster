package net.patrykdobrowolski.igor.adapter.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "igor.security.tokens")
public record TokenSecurityProperties(
        String pepper
) {
    public TokenSecurityProperties {
        if (pepper == null || pepper.isBlank()) {
            throw new IllegalArgumentException("igor.security.tokens.pepper must not be blank");
        }
    }
}
