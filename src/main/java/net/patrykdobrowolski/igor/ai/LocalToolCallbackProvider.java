package net.patrykdobrowolski.igor.ai;

import net.patrykdobrowolski.igor.model.Role;
import org.jspecify.annotations.NonNull;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;

import java.util.Arrays;
import java.util.Set;
import java.util.function.UnaryOperator;

public class LocalToolCallbackProvider implements ScopedToolCallbackProvider {

    private final Set<Role> allowedRoles;
    private final ToolCallback[] callbacks;

    public LocalToolCallbackProvider(
            Set<Role> allowedRoles,
            UnaryOperator<ToolCallback> decorator,
            Object... toolObjects
    ) {
        this.allowedRoles = Set.copyOf(allowedRoles);
        this.callbacks = Arrays.stream(
                        MethodToolCallbackProvider.builder()
                                .toolObjects(toolObjects)
                                .build()
                                .getToolCallbacks()
                )
                .map(decorator)
                .toArray(ToolCallback[]::new);
    }

    @Override
    public boolean isAllowedFor(Role role) {
        return allowedRoles.contains(role);
    }

    @Override
    public ToolCallback @NonNull [] getToolCallbacks() {
        return callbacks;
    }
}
