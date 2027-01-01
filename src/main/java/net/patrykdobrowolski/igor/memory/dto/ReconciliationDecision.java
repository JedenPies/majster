package net.patrykdobrowolski.igor.memory.dto;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import net.patrykdobrowolski.igor.model.MemoryScope;

import java.util.List;

public record ReconciliationDecision(
        ReconciliationAction action,
        List<String> targetIds,
        @JsonPropertyDescription("Imię osoby (np. 'Patryk', 'Ania') lub konkretny obiekt w domu ('Dom'). NIGDY temat ani kategoria.")
        String finalSubject,
        String finalContent,
        MemoryScope finalScope,
        Boolean isCore,
        String expiresAtIso
) {
}