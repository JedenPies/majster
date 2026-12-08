package net.patrykdobrowolski.igor.security;

import lombok.extern.slf4j.Slf4j;
import net.patrykdobrowolski.igor.model.AppUser;
import org.jspecify.annotations.NonNull;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.metadata.ToolMetadata;

@Slf4j
public class AuthorizedToolCallback implements ToolCallback {

    private final ToolCallback delegate;
    private final AccessControlService accessControlService;

    public AuthorizedToolCallback(ToolCallback delegate, AccessControlService accessControlService) {
        this.delegate = delegate;
        this.accessControlService = accessControlService;
    }

    @Override
    public @NonNull ToolDefinition getToolDefinition() {
        return delegate.getToolDefinition();
    }

    @Override
    public @NonNull ToolMetadata getToolMetadata() {
        return delegate.getToolMetadata();
    }

    @Override
    public @NonNull String call(@NonNull String toolInput) {
        return call(toolInput, null);
    }

    @Override
    public @NonNull String call(@NonNull String toolInput, ToolContext toolContext) {
        AppUser user = CallerContext.resolve(toolContext);
        String toolName = getToolDefinition().name();

        var decision = accessControlService.authorize(user, toolName, toolInput);
        if (!decision.allowed()) {
            log.warn("Odmowa wywołania narzędzia '{}' dla użytkownika '{}' (rola={}): {} | input={}",
                    toolName, user.name(), user.role(), decision.reason(), toolInput);
            return "ACCESS DENIED: " + decision.reason();
        }

        log.debug("Autoryzowano narzędzie '{}' dla użytkownika '{}' | input={}",
                toolName, user.name(), toolInput);
        return delegate.call(toolInput, toolContext);
    }
}