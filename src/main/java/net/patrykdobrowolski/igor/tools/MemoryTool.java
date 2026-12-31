package net.patrykdobrowolski.igor.tools;

import lombok.RequiredArgsConstructor;
import net.patrykdobrowolski.igor.model.AppUser;
import net.patrykdobrowolski.igor.model.Memory;
import net.patrykdobrowolski.igor.model.Role;
import net.patrykdobrowolski.igor.model.ScoredMemory;
import net.patrykdobrowolski.igor.port.MemoryRepository;
import net.patrykdobrowolski.igor.security.CallerContext;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class MemoryTool implements HouseholdAITool {

    private static final double SEARCH_MAX_DISTANCE = 0.62;
    private static final int DEFAULT_SEARCH_LIMIT = 5;
    private static final int MAX_SEARCH_LIMIT = 15;
    private static final ZoneId WARSAW_ZONE = ZoneId.of("Europe/Warsaw");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

    private final MemoryRepository memoryRepository;
    private final EmbeddingModel embeddingModel;

    @Tool(description = "Przeszukuje semantycznie długoterminową pamięć Igora (fakty prywatne użytkownika oraz wspólne domowe). " +
            "Używaj zawsze, gdy chcesz przypomnieć sobie preferencje, ustalenia, informacje o domownikach lub sprzętach, " +
            "a także zanim potwierdzisz prośbę o zapomnienie czegoś — żeby sprawdzić, czy pasujących wspomnień nie jest kilka.")
    public String searchMemories(
            @ToolParam(description = "Zapytanie opisujące szukany temat lub fakt, np. 'preferencje kawy Patryka' albo 'sprawy z piątku'") String query,
            @ToolParam(required = false, description = "Maksymalna liczba wyników (domyślnie 5, maks. 15)") Integer limit,
            ToolContext toolContext
    ) {
        AppUser caller = CallerContext.resolve(toolContext);
        if (caller.role() == Role.GUEST) {
            return "ACCESS DENIED: Goście nie mają dostępu do pamięci długoterminowej.";
        }
        if (query == null || query.isBlank()) {
            return "ERROR: Zapytanie nie może być puste.";
        }

        int effectiveLimit = limit == null ? DEFAULT_SEARCH_LIMIT : Math.clamp(limit, 1, MAX_SEARCH_LIMIT);
        float[] queryEmbedding = embeddingModel.embed(query.trim());

        List<ScoredMemory> hits = memoryRepository.searchSimilar(
                caller.uuid(), queryEmbedding, SEARCH_MAX_DISTANCE, effectiveLimit
        );

        if (hits.isEmpty()) {
            return "Brak pasujących wspomnień dla zapytania: " + query;
        }

        return hits.stream()
                .map(this::formatHit)
                .collect(Collectors.joining("\n"));
    }

    private String formatHit(ScoredMemory hit) {
        Memory m = hit.memory();
        String expiry = m.expiresAt() != null
                ? " | wygasa: " + DATE_FORMATTER.format(m.expiresAt().atZone(WARSAW_ZONE))
                : "";
        return "- [%s | %s | trafność: %.2f] %s%s".formatted(
                m.scope(),
                m.subject(),
                hit.similarity(),
                m.content(),
                expiry
        );
    }
}