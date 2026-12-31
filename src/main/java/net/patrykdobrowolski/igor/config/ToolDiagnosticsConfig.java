package net.patrykdobrowolski.igor.config;

import lombok.extern.slf4j.Slf4j;
import net.patrykdobrowolski.igor.ai.ScopedToolCallbackProvider;
import net.patrykdobrowolski.igor.model.Memory;
import net.patrykdobrowolski.igor.model.MemoryScope;
import net.patrykdobrowolski.igor.model.MemoryStatus;
import net.patrykdobrowolski.igor.model.ScoredMemory;
import net.patrykdobrowolski.igor.port.MemoryRepository;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Configuration
@Slf4j
public class ToolDiagnosticsConfig {

    @Bean
    ApplicationRunner logRegisteredTools(List<ScopedToolCallbackProvider> providers) {
        return args -> {
            log.info("=== Zarejestrowane narzędzia AI ({} providerów) ===", providers.size());
            for (ScopedToolCallbackProvider provider : providers) {
                for (ToolCallback callback : provider.getToolCallbacks()) {
                    ToolDefinition def = callback.getToolDefinition();
                    log.info("Tool: {} | Opis: {} | Schema: {}",
                            def.name(),
                            def.description(),
                            def.inputSchema());
                }
            }
        };
    }

//    @Bean
    ApplicationRunner memoryRepoSmokeTest(MemoryRepository repo, EmbeddingModel embeddingModel) {
        return args -> {
            UUID patrykId = UUID.fromString("11111111-1111-1111-1111-111111111111");
            Instant now = Instant.now();

            Memory coffee = new Memory(
                    UUID.randomUUID(), MemoryScope.USER_PRIVATE, patrykId,
                    "Patryk", "Patryk pije kawę z mlekiem",
                    false, MemoryStatus.ACTIVE, null, null, now, now
            );
            repo.save(coffee, embeddingModel.embed(coffee.subject() + ": " + coffee.content()));

            float[] queryVec = embeddingModel.embed("Patryk odstawił nabiał");
            List<ScoredMemory> hits = repo.searchSimilar(patrykId, queryVec, 0.8, 5);
            hits.forEach(h -> log.info("Trafienie [sim={}]: {}", String.format("%.3f", h.similarity()), h.memory().content()));

            repo.deleteById(coffee.id());
        };
    }

}
