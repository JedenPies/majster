package net.patrykdobrowolski.majster.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;

@RequiredArgsConstructor
@Slf4j
public class LoggingToolCallback implements ToolCallback {

    private final ToolCallback delegate;

    @Override
    public @NonNull ToolDefinition getToolDefinition() {
        return delegate.getToolDefinition();
    }

    @Override
    public @NonNull String call(@NonNull String toolInput) {
        log.debug("Calling tool {}, input {}", this.getToolDefinition().name(), toolInput);
        String result = delegate.call(toolInput);
        log.debug("Tool result: {}", result);
        return result;
    }

    public @NonNull String call(@NonNull String toolInput, ToolContext toolContext) {

        log.debug("Calling tool {}, input {}, context {}", this.getToolDefinition().name(), toolInput, toolContext);
        String result = delegate.call(toolInput, toolContext);
        log.debug("Tool result: {}", result);
        return result;
    }
}
