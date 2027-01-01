package net.patrykdobrowolski.igor.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "igor.web-search")
public record WebSearchProperties(
        boolean enabled,
        BraveProperties brave,
        TavilyProperties tavily,
        int maxResults,
        int maxSnippetChars
) {
    public WebSearchProperties {
        brave = brave != null ? brave : BraveProperties.defaults();
        maxResults = maxResults > 0 ? maxResults : 5;
        maxSnippetChars = maxSnippetChars > 0 ? maxSnippetChars : 300;
    }

    public record BraveProperties(
            String baseUrl,
            String apiKey,
            Duration connectTimeout,
            Duration readTimeout
    ) {
        public static BraveProperties defaults() {
            return new BraveProperties(
                    "https://api.search.brave.com",
                    "",
                    Duration.ofSeconds(3),
                    Duration.ofSeconds(6)
            );
        }

        public boolean hasApiKey() {
            return apiKey != null && !apiKey.isBlank();
        }
    }

    public record TavilyProperties(
            String baseUrl,
            String apiKey,
            Duration connectTimeout,
            Duration readTimeout
    ) {
        public static TavilyProperties defaults() {
            return new TavilyProperties(
                    "https://api.tavily.com",
                    "",
                    Duration.ofSeconds(3),
                    Duration.ofSeconds(8)
            );
        }

        public boolean hasApiKey() {
            return apiKey != null && !apiKey.isBlank();
        }
    }
}