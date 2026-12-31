package net.patrykdobrowolski.igor.adapter.search;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.patrykdobrowolski.igor.model.WebSearchRequest;
import net.patrykdobrowolski.igor.model.WebSearchResult;
import net.patrykdobrowolski.igor.port.WebSearchClient;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class ChainedWebSearchClient implements WebSearchClient {

    private final List<WebSearchProvider> providers;

    @Override
    public boolean isAvailable() {
        return providers.stream().anyMatch(WebSearchProvider::isAvailable);
    }

    @Override
    public List<WebSearchResult> search(WebSearchRequest request) {
        Exception lastError = null;

        for (WebSearchProvider provider : providers) {
            if (!provider.isAvailable()) {
                continue;
            }
            try {
                return provider.search(request);
            } catch (Exception e) {
                lastError = e;
                log.warn("Dostawca wyszukiwania '{}' zawiódł dla '{}': {}",
                        provider.name(), request.query(), e.getMessage());
            }
        }

        if (lastError != null) {
            throw new IllegalStateException("Wszyscy dostawcy wyszukiwania zawiedli", lastError);
        }
        return List.of();
    }
}