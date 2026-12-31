package net.patrykdobrowolski.igor.model;

public record WebSearchRequest(
        String query,
        int maxResults,
        int maxSnippetChars
) {
    public WebSearchRequest {
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("query must not be blank");
        }
        if (maxResults <= 0) {
            throw new IllegalArgumentException("maxResults must be positive");
        }
        if (maxSnippetChars <= 0) {
            throw new IllegalArgumentException("maxSnippetChars must be positive");
        }
    }
}