package net.patrykdobrowolski.igor.config;

import net.patrykdobrowolski.igor.ai.LocalToolCallbackProvider;
import net.patrykdobrowolski.igor.ai.ScopedToolCallbackProvider;
import net.patrykdobrowolski.igor.model.Role;
import net.patrykdobrowolski.igor.tools.ClockTool;
import net.patrykdobrowolski.igor.tools.HouseholdAITool;
import net.patrykdobrowolski.igor.tools.PublicAITool;
import net.patrykdobrowolski.igor.tools.WeatherTool;
import net.patrykdobrowolski.igor.tools.WebFetchTool;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Set;
import java.util.function.UnaryOperator;

@Configuration
public class LocalToolsConfig {

    private final static UnaryOperator<ToolCallback> LOGGING_DECORATOR = LoggingToolCallback::new;

    @Bean
    public ScopedToolCallbackProvider publicLocalTools(List<PublicAITool> tools) {
        return new LocalToolCallbackProvider(Set.of(Role.values()), LOGGING_DECORATOR, tools.toArray());
    }

    @Bean
    public ScopedToolCallbackProvider householdLocalTools(List<HouseholdAITool> tools) {
        return new LocalToolCallbackProvider(Set.of(Role.ADMIN, Role.HOUSEHOLD_MEMBER), LOGGING_DECORATOR, tools.toArray());
    }
}
