package net.patrykdobrowolski.igor.ai;

import net.patrykdobrowolski.igor.model.Role;
import org.springframework.ai.tool.ToolCallbackProvider;

public interface ScopedToolCallbackProvider extends ToolCallbackProvider {

    boolean isAllowedFor(Role role);
}
