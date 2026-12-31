package net.patrykdobrowolski.igor.port;

import net.patrykdobrowolski.igor.model.ExtractionContext;

import java.util.Collection;
import java.util.UUID;

public interface ExtractionContextProvider {

    ExtractionContext loadContext(String conversationId, Collection<UUID> participantUserIds);
}