package net.patrykdobrowolski.igor.model;

import java.time.Instant;

public record ConversationTurnCompletedEvent(
        String conversationId,
        AppUser caller,
        String userMessage,
        String assistantMessage,
        Instant occurredAt
) {
}