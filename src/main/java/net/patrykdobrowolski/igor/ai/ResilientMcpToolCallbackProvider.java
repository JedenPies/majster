package net.patrykdobrowolski.igor.ai;

import io.modelcontextprotocol.client.McpSyncClient;
import lombok.extern.slf4j.Slf4j;
import net.patrykdobrowolski.igor.model.Role;
import org.jspecify.annotations.NonNull;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.tool.ToolCallback;

import java.util.Arrays;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

@Slf4j
public class ResilientMcpToolCallbackProvider implements ScopedToolCallbackProvider, AutoCloseable {

    private final String serverName;
    private final Supplier<McpSyncClient> clientFactory;
    private final Predicate<ToolCallback> toolFilter;
    private final UnaryOperator<ToolCallback> toolDecorator;
    private final Set<Role> allowedRoles;
    private final AtomicReference<McpSyncClient> activeClient = new AtomicReference<>();
    private final AtomicReference<ToolCallback[]> cachedCallbacks = new AtomicReference<>(new ToolCallback[0]);


    public ResilientMcpToolCallbackProvider(
            String serverName, Supplier<McpSyncClient> clientFactory, Predicate<ToolCallback> toolFilter,
            UnaryOperator<ToolCallback> toolDecorator) {
        this(serverName, clientFactory, toolFilter, toolDecorator, Set.of(Role.values()));
    }

    public ResilientMcpToolCallbackProvider(
            String serverName, Supplier<McpSyncClient> clientFactory, Predicate<ToolCallback> toolFilter,
            UnaryOperator<ToolCallback> toolDecorator, Set<Role> allowedRoles) {
        this.serverName = serverName;
        this.clientFactory = clientFactory;
        this.toolFilter = toolFilter;
        this.toolDecorator = toolDecorator;
        this.allowedRoles = Set.copyOf(allowedRoles);
        tryConnect();
    }

    public synchronized void tryConnect() {
        if (activeClient.get() != null) {
            return;
        }
        McpSyncClient client = null;
        try {
            client = clientFactory.get();
            client.initialize();

            ToolCallback[] rawTools = SyncMcpToolCallbackProvider.builder()
                    .mcpClients(client)
                    .build()
                    .getToolCallbacks();
            ToolCallback[] tools = Arrays.stream(rawTools)
                    .filter(toolFilter)
                    .map(toolDecorator)
                    .toArray(ToolCallback[]::new);

            activeClient.set(client);
            cachedCallbacks.set(tools);
            log.info("Połączono z serwerem MCP '{}' (załadowano {} narzędzi)", serverName, tools.length);
        } catch (Exception e) {
            log.warn("Serwer MCP '{}' niedostępny — uruchomiono bez jego narzędzi ({})", serverName, e.getMessage());
            safeClose(client);
        }
    }

    public boolean isConnected() {
        return activeClient.get() != null;
    }

    @Override
    public ToolCallback @NonNull [] getToolCallbacks() {
        return cachedCallbacks.get();
    }

    @Override
    public void close() {
        cachedCallbacks.set(new ToolCallback[0]);
        safeClose(activeClient.getAndSet(null));
    }

    @Override
    public boolean isAllowedFor(Role role) {
        return this.allowedRoles.contains(role);
    }

    private void safeClose(McpSyncClient client) {
        if (client != null) {
            try {
                client.close();
            } catch (Exception ignored) {
            }
        }
    }
}
