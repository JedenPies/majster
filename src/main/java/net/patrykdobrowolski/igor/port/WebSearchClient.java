package net.patrykdobrowolski.igor.port;

import net.patrykdobrowolski.igor.model.WebSearchRequest;
import net.patrykdobrowolski.igor.model.WebSearchResult;

import java.util.List;

public interface WebSearchClient {

    boolean isAvailable();
    List<WebSearchResult> search(WebSearchRequest request);
}