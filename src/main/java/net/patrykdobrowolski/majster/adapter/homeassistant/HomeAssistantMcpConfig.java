package net.patrykdobrowolski.majster.adapter.homeassistant;

import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import org.springframework.ai.mcp.customizer.McpClientCustomizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class HomeAssistantMcpConfig {

    @Bean
    McpClientCustomizer<HttpClientStreamableHttpTransport.Builder> homeAssistantAuthCustomizer(
            @Value("${home-assistant.token}") String haToken) {
        return (name, builder) -> {
            if ("home-assistant".equals(name)) {
                builder.addHttpRequestCustomizer((request, method, endpoint, body, context) ->
                        request.header("Authorization", "Bearer " + haToken));
            }
        };
    }
}

