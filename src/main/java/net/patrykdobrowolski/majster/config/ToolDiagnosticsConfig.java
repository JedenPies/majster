package net.patrykdobrowolski.majster.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
@Slf4j
public class ToolDiagnosticsConfig {

    @Bean
    ApplicationRunner logRegisteredTools(List<ToolCallbackProvider> providers) {
        return args -> {
            log.info("=== Zarejestrowane narzędzia AI ({} providerów) ===", providers.size());
            for (ToolCallbackProvider provider : providers) {
                for (ToolCallback callback : provider.getToolCallbacks()) {
                    ToolDefinition def = callback.getToolDefinition();
//                    log.info("Tool: {} | Opis: {} | Schema: {}",
//                            def.name(),
//                            def.description(),
//                            def.inputSchema());
                    log.info("Tool: {}", def.name());
                }
            }
        };
    }
}
