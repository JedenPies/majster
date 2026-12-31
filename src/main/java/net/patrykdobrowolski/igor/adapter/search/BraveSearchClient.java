package net.patrykdobrowolski.igor.adapter.search;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.extern.slf4j.Slf4j;
import net.patrykdobrowolski.igor.config.WebSearchProperties;
import net.patrykdobrowolski.igor.model.WebSearchRequest;
import net.patrykdobrowolski.igor.model.WebSearchResult;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

@Slf4j
@Component
@Order(1)
public class BraveSearchClient implements WebSearchProvider {

    private static final String PROVIDER_NAME = "brave";

    private final WebSearchProperties properties;
    private final RestClient restClient;

    public BraveSearchClient(WebSearchProperties properties) {
        this.properties = properties;
        var brave = properties.brave();

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(brave.connectTimeout());
        requestFactory.setReadTimeout(brave.readTimeout());

        this.restClient = RestClient.builder()
                .baseUrl(brave.baseUrl())
                .requestFactory(requestFactory)
                .build();
    }

    @Override
    public String name() {
        return PROVIDER_NAME;
    }

    @Override
    public boolean isAvailable() {
        return properties.enabled() && properties.brave().hasApiKey();
    }

    @Override
    public List<WebSearchResult> search(WebSearchRequest request) {
        if (!isAvailable()) {
            return List.of();
        }

        int count = Math.clamp(request.maxResults(), 1, 20);

        BraveWebSearchResponse response = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/res/v1/web/search")
                        .queryParam("q", request.query().trim())
                        .queryParam("count", count)
                        .build())
                .header("X-Subscription-Token", properties.brave().apiKey().trim())
                .retrieve()
                .onStatus(HttpStatusCode::isError, (req, res) -> {
                    throw new IllegalStateException(
                            "Brave Search HTTP " + res.getStatusCode().value()
                    );
                })
                .body(BraveWebSearchResponse.class);

        if (response == null || response.web() == null || response.web().results() == null) {
            return List.of();
        }

        return response.web().results().stream()
                .limit(request.maxResults())
                .map(item -> new WebSearchResult(
                        PROVIDER_NAME,
                        safeText(item.title()),
                        safeText(item.url()),
                        truncate(safeText(item.description()), request.maxSnippetChars())
                ))
                .toList();
    }

    private String safeText(String value) {
        return value == null ? "" : value.trim();
    }

    private String truncate(String text, int maxChars) {
        if (text.length() <= maxChars) {
            return text;
        }
        return text.substring(0, Math.max(0, maxChars - 1)).trim() + "…";
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record BraveWebSearchResponse(WebSection web) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record WebSection(List<BraveResult> results) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record BraveResult(String title, String url, String description) {}
}