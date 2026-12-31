package net.patrykdobrowolski.igor.memory;

import net.patrykdobrowolski.igor.ai.UpcomingCalendar;
import net.patrykdobrowolski.igor.memory.dto.MemoryCandidate;
import net.patrykdobrowolski.igor.model.ConversationTurn;
import net.patrykdobrowolski.igor.model.ExtractionContext;
import net.patrykdobrowolski.igor.model.Memory;
import net.patrykdobrowolski.igor.model.ScoredMemory;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class MemoryPromptFormatter {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public String formatExtractionPrompt(ExtractionContext context, List<ConversationTurn> pendingTurns) {
        return """
                === KALENDARZ ===
                %s

                === PAMIĘĆ PODRĘCZNA (aktywne fakty is_core — tylko dla kontekstu) ===
                %s

                === WCZEŚNIEJSZY KONTEKST (już przeanalizowany — TYLKO DO ODCZYTU) ===
                %s

                === NOWE TURY (DO PRZEANALIZOWANIA) ===
                %s
                """.formatted(
                UpcomingCalendar.formatNowWithUpcomingWeek(),
                formatCoreMemories(context.coreMemories()),
                formatTurns(context.recentTurns()),
                formatTurns(pendingTurns)
        );
    }

    public String formatReconciliationPrompt(MemoryCandidate candidate, List<ScoredMemory> neighbors) {
        return """
                === NOWY KANDYDAT ===
                Intencja: %s
                Podmiot: %s
                Treść: %s
                Zakres: %s
                isCore: %s
                Wygasa: %s

                === ISTNIEJĄCE PODOBNE WSPOMNIENIA ===
                %s
                """.formatted(
                candidate.intent(),
                candidate.subject(),
                candidate.content(),
                candidate.scope(),
                candidate.isCore(),
                candidate.expiresAtIso(),
                formatNeighbors(neighbors)
        );
    }

    private String formatCoreMemories(List<Memory> coreMemories) {
        if (coreMemories.isEmpty()) {
            return "(brak)";
        }
        return coreMemories.stream()
                .map(m -> "- [%s | %s] %s".formatted(m.scope(), m.subject(), m.content()))
                .collect(Collectors.joining("\n"));
    }

    private String formatTurns(List<ConversationTurn> turns) {
        if (turns.isEmpty()) {
            return "(brak)";
        }
        return turns.stream()
                .map(t -> {
                    String time = TIME_FMT.format(t.occurredAt().atZone(UpcomingCalendar.WARSAW_ZONE));
                    return "[%s] %s: %s\n[%s] Igor: %s".formatted(
                            time, t.speakerName(), t.userMessage(),
                            time, t.assistantMessage()
                    );
                })
                .collect(Collectors.joining("\n---\n"));
    }

    private String formatNeighbors(List<ScoredMemory> neighbors) {
        return neighbors.stream()
                .map(hit -> {
                    Memory m = hit.memory();
                    return "- UUID: %s | zakres: %s | podmiot: %s | core: %s | podobieństwo: %.2f | treść: %s"
                            .formatted(m.id(), m.scope(), m.subject(), m.isCore(), hit.similarity(), m.content());
                })
                .collect(Collectors.joining("\n"));
    }
}