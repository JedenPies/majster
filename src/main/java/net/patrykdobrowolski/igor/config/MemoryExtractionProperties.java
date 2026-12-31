package net.patrykdobrowolski.igor.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

@ConfigurationProperties(prefix = "igor.memory.extraction")
public record MemoryExtractionProperties(
        @DefaultValue("true") boolean enabled,
        @DefaultValue("openai/gpt-4.1-mini") String model,
        @DefaultValue("0.0") double temperature,
        @DefaultValue("45s") Duration debounceDelay,
        @DefaultValue("6") int contextWindowTurns,
        @DefaultValue("15") int coreMemoryLimit,
        @DefaultValue("7") int bufferRetentionDays
) {
}