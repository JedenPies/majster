package net.patrykdobrowolski.igor.model;

import java.time.Instant;
import java.util.UUID;

public record ConversationTurn(
        UUID id,
        String conversationId,
        UUID userId,
        String speakerName,
        String userMessage,
        String assistantMessage,
        Instant occurredAt,
        boolean processed
) {
}