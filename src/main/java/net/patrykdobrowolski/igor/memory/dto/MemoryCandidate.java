package net.patrykdobrowolski.igor.memory.dto;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import net.patrykdobrowolski.igor.model.MemoryScope;

public record MemoryCandidate(
        CandidateIntent intent,
        String speakerName,
        @JsonPropertyDescription("Imię osoby, której dotyczy fakt (np. 'Patryk', 'Ania', 'Rodzice') albo obiekt w domu ('Dom', 'Zmywarka'). NIGDY temat, kategoria ani tytuł notatki.")
        String subject,
        String content,
        MemoryScope scope,
        Boolean isCore,
        String expiresAtIso
) {
}