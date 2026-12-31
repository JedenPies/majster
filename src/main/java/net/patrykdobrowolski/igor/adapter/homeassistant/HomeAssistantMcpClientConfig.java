package net.patrykdobrowolski.igor.adapter.homeassistant;

import lombok.RequiredArgsConstructor;
import net.patrykdobrowolski.igor.ai.ResilientMcpToolCallbackProvider;
import net.patrykdobrowolski.igor.config.LoggingToolCallback;
import net.patrykdobrowolski.igor.config.McpClientsConfig;
import net.patrykdobrowolski.igor.security.AccessControlService;
import net.patrykdobrowolski.igor.security.AuthorizedToolCallback;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.time.Duration;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

@Configuration
@RequiredArgsConstructor
@Profile("!no-ha")
public class HomeAssistantMcpClientConfig {

    private final AccessControlService accessControlService;

    private final static Set<String> blockedHaTools = Set.of(
            "assist_satellite__HassBroadcast",
            "llm__GetDateTime"
    );

    @Bean
    @ConditionalOnProperty(prefix = "igor.mcp.home-assistant", name = "enabled", havingValue = "true", matchIfMissing = true)
    ResilientMcpToolCallbackProvider homeAssistantMcpProvider(
            @Value("${igor.mcp.home-assistant.base-url}") String baseUrl,
            @Value("${igor.mcp.home-assistant.endpoint:/api/mcp}") String endpoint,
            @Value("${igor.mcp.home-assistant.token:}") String token,
            @Value("${igor.mcp.connect-timeout:30s}") Duration connectTimeout,
            @Value("${igor.mcp.request-timeout:30s}") Duration requestTimeout,
            @Value("${igor.mcp.client-name:igor-mcp-client}") String clientName,
            @Value("${igor.mcp.client-version:1.0.0}") String clientVersion
    ) {
        Predicate<ToolCallback> haFilter = tc -> !blockedHaTools.contains(tc.getToolDefinition().name());
        UnaryOperator<ToolCallback> toolDecorator =
                cb -> new LoggingToolCallback(new AuthorizedToolCallback(cb, accessControlService));
        return new ResilientMcpToolCallbackProvider(
                "home-assistant",
                () -> McpClientsConfig.buildStreamableHttpClient(
                        "home-assistant", baseUrl, endpoint, token, connectTimeout, requestTimeout,
                        clientName, clientVersion),
                haFilter, toolDecorator
        );
    }


}
