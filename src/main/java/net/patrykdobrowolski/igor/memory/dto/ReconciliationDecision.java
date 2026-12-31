package net.patrykdobrowolski.igor.memory.dto;

import net.patrykdobrowolski.igor.model.MemoryScope;

import java.util.List;

public record ReconciliationDecision(
        ReconciliationAction action,
        List<String> targetIds,
        String finalSubject,
        String finalContent,
        MemoryScope finalScope,
        Boolean isCore,
        String expiresAtIso
) {
}