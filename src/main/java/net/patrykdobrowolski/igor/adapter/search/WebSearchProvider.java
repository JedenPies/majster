package net.patrykdobrowolski.igor.adapter.search;

import net.patrykdobrowolski.igor.model.WebSearchRequest;
import net.patrykdobrowolski.igor.model.WebSearchResult;

import java.util.List;

public interface WebSearchProvider {

    String name();
    boolean isAvailable();
    List<WebSearchResult> search(WebSearchRequest request);
}