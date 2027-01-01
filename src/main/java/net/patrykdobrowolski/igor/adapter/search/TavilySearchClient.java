package net.patrykdobrowolski.igor.adapter.search;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.extern.slf4j.Slf4j;
import net.patrykdobrowolski.igor.config.WebSearchProperties;
import net.patrykdobrowolski.igor.model.WebSearchRequest;
import net.patrykdobrowolski.igor.model.WebSearchResult;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

@Slf4j
@Component
@Order(1)
public class TavilySearchClient implements WebSearchProvider {

    private static final String PROVIDER_NAME = "tavily";

    private final WebSearchProperties properties;
    private final RestClient restClient;

    public TavilySearchClient(WebSearchProperties properties) {
        this.properties = properties;
        var tavily = properties.tavily();

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(tavily.connectTimeout());
        requestFactory.setReadTimeout(tavily.readTimeout());

        this.restClient = RestClient.builder()
                .baseUrl(tavily.baseUrl())
                .requestFactory(requestFactory)
                .build();
    }

    @Override
    public String name() {
        return PROVIDER_NAME;
    }

    @Override
    public boolean isAvailable() {
        return properties.enabled() && properties.tavily().hasApiKey();
    }

    @Override
    public List<WebSearchResult> search(WebSearchRequest request) {
        if (!isAvailable()) {
            return List.of();
        }

        int maxResults = Math.clamp(request.maxResults(), 1, 20);
        var body = new TavilySearchRequest(request.query().trim(), maxResults);

        TavilySearchResponse response = restClient.post()
                .uri("/search")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + properties.tavily().apiKey().trim())
                .body(body)
                .retrieve()
                .onStatus(HttpStatusCode::isError, (req, res) -> {
                    throw new IllegalStateException(
                            "Tavily Search HTTP " + res.getStatusCode().value()
                    );
                })
                .body(TavilySearchResponse.class);

        if (response == null || response.results() == null) {
            return List.of();
        }

        return response.results().stream()
                .limit(request.maxResults())
                .map(item -> new WebSearchResult(
                        PROVIDER_NAME,
                        safeText(item.title()),
                        safeText(item.url()),
                        truncate(safeText(item.content()), request.maxSnippetChars())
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

    private record TavilySearchRequest(
            String query,
            @JsonProperty("max_results") int maxResults
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record TavilySearchResponse(List<TavilyResult> results) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record TavilyResult(String title, String url, String content) {}
}