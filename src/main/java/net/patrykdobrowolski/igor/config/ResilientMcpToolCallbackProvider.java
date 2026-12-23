package net.patrykdobrowolski.igor.config;

import io.modelcontextprotocol.client.McpSyncClient;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;

import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

@Slf4j
public class ResilientMcpToolCallbackProvider implements ToolCallbackProvider, AutoCloseable {

    private final String serverName;
    private final Supplier<McpSyncClient> clientFactory;
    private final AtomicReference<McpSyncClient> activeClient = new AtomicReference<>();
    private final AtomicReference<ToolCallback[]> cachedCallbacks = new AtomicReference<>(new ToolCallback[0]);

    public ResilientMcpToolCallbackProvider(String serverName, Supplier<McpSyncClient> clientFactory) {
        this.serverName = serverName;
        this.clientFactory = clientFactory;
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

            ToolCallback[] tools = SyncMcpToolCallbackProvider.builder()
                    .mcpClients(client)
                    .build()
                    .getToolCallbacks();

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

    private void safeClose(McpSyncClient client) {
        if (client != null) {
            try {
                client.close();
            } catch (Exception ignored) {
            }
        }
    }
}
