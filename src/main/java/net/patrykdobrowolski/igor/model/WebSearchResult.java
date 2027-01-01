package net.patrykdobrowolski.igor.model;

public record WebSearchResult(
        String provider,
        String title,
        String url,
        String snippet
) {}