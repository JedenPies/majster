package net.patrykdobrowolski.igor.config;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema;
import net.patrykdobrowolski.igor.ai.ResilientMcpToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;

@Configuration
@EnableScheduling
public class McpClientsConfig {

    public static McpSyncClient buildStreamableHttpClient(
            String serverName,
            String baseUrl,
            String endpoint,
            String bearerToken,
            Duration connectTimeout,
            Duration requestTimeout,
            String clientName,
            String clientVersion
    ) {
        var transportBuilder = HttpClientStreamableHttpTransport.builder(baseUrl)
                .endpoint(endpoint)
                .clientBuilder(HttpClient.newBuilder().connectTimeout(connectTimeout));

        if (bearerToken != null && !bearerToken.isBlank()) {
            transportBuilder.addHttpRequestCustomizer((requestBuilder, method, uri, body, context) ->
                    requestBuilder.header("Authorization", "Bearer " + bearerToken)
            );
        }

        return McpClient.sync(transportBuilder.build())
                .clientInfo(McpSchema.Implementation.builder(clientName + " (" + serverName + ")", clientVersion).build())
                .requestTimeout(requestTimeout)
                .build();
    }

    @Bean
    McpReconnectScheduler mcpReconnectScheduler(List<ResilientMcpToolCallbackProvider> providers) {
        return new McpReconnectScheduler(providers);
    }

    static class McpReconnectScheduler {

        private final List<ResilientMcpToolCallbackProvider> providers;

        McpReconnectScheduler(List<ResilientMcpToolCallbackProvider> providers) {
            this.providers = providers;
        }

        @Scheduled(fixedDelayString = "${igor.mcp.reconnect-interval:60000}")
        void reconnectDisconnected() {
            providers.stream()
                    .filter(p -> !p.isConnected())
                    .forEach(ResilientMcpToolCallbackProvider::tryConnect);
        }
    }
}
