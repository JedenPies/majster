package net.patrykdobrowolski.igor.memory.dto;

import net.patrykdobrowolski.igor.model.MemoryScope;

public record MemoryCandidate(
        CandidateIntent intent,
        String speakerName,
        String subject,
        String content,
        MemoryScope scope,
        Boolean isCore,
        String expiresAtIso
) {
}