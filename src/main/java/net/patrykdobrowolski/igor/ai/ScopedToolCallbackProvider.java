package net.patrykdobrowolski.igor.ai;

import net.patrykdobrowolski.igor.model.Role;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;

public interface ScopedToolCallbackProvider {

    boolean isAllowedFor(Role role);
    ToolCallback[] getToolCallbacks();
}
