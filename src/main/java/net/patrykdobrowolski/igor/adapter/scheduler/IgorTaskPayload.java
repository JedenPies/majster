package net.patrykdobrowolski.igor.adapter.scheduler;

import java.util.UUID;

public record IgorTaskPayload(
        UUID appUserId,
        String requestedByName,
        String instruction
) {}
