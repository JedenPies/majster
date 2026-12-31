package net.patrykdobrowolski.igor.model;

import java.util.List;

public record ExtractionContext(
        List<ConversationTurn> recentTurns,
        List<Memory> coreMemories
) {
}