package net.patrykdobrowolski.igor.config;

import net.patrykdobrowolski.igor.ai.LocalToolCallbackProvider;
import net.patrykdobrowolski.igor.ai.ScopedToolCallbackProvider;
import net.patrykdobrowolski.igor.model.Role;
import net.patrykdobrowolski.igor.tools.ClockTool;
import net.patrykdobrowolski.igor.tools.WeatherTool;
import net.patrykdobrowolski.igor.tools.WebFetchTool;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Set;
import java.util.function.UnaryOperator;

@Configuration
public class LocalToolsConfig {

    private final static UnaryOperator<ToolCallback> LOGGING_DECORATOR = LoggingToolCallback::new;

    @Bean
    public ScopedToolCallbackProvider publicL1ocalTools(ClockTool clockTool, WeatherTool weatherTool) {
        return new LocalToolCallbackProvider(Set.of(Role.values()), LOGGING_DECORATOR, clockTool, weatherTool);
    }

    @Bean
    public ScopedToolCallbackProvider householdLocalTools(WebFetchTool webFetchTool) {
        return new LocalToolCallbackProvider(Set.of(Role.ADMIN, Role.HOUSEHOLD_MEMBER), LOGGING_DECORATOR, webFetchTool);
    }
}
