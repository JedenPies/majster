package net.patrykdobrowolski.igor.memory;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.patrykdobrowolski.igor.memory.dto.CandidateIntent;
import net.patrykdobrowolski.igor.memory.dto.MemoryCandidate;
import net.patrykdobrowolski.igor.memory.dto.ReconciliationDecision;
import net.patrykdobrowolski.igor.model.ConversationTurn;
import net.patrykdobrowolski.igor.model.ExtractionContext;
import net.patrykdobrowolski.igor.model.ScoredMemory;
import net.patrykdobrowolski.igor.port.ExtractionContextProvider;
import net.patrykdobrowolski.igor.port.MemoryBufferRepository;
import net.patrykdobrowolski.igor.port.MemoryRepository;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class MemoryExtractorService {

    private static final double NEIGHBOR_MAX_DISTANCE = 0.62;
    private static final int NEIGHBOR_LIMIT = 5;

    private final MemoryBufferRepository bufferRepository;
    private final MemoryRepository memoryRepository;
    private final ExtractionContextProvider contextProvider;
    private final EmbeddingModel embeddingModel;
    private final MemoryCandidateExtractor candidateExtractor;
    private final MemoryReconciler reconciler;
    private final MemoryMutationService mutationService;

    public boolean extractForConversation(String conversationId) {
        List<ConversationTurn> pendingTurns = bufferRepository.findUnprocessed(conversationId);
        if (pendingTurns.isEmpty()) {
            log.debug("Brak nieprzetworzonych tur w buforze dla sesji '{}'", conversationId);
            return false;
        }

        List<UUID> pendingIds = pendingTurns.stream().map(ConversationTurn::id).toList();
        Set<UUID> participantIds = pendingTurns.stream()
                .map(ConversationTurn::userId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<String, UUID> speakerToUserId = buildSpeakerMap(pendingTurns);
        UUID defaultOwnerId = pendingTurns.getLast().userId();

        ExtractionContext context = contextProvider.loadContext(conversationId, participantIds);
        log.info("Start ekstrakcji pamięci dla sesji '{}' (nowe tury: {}, kontekst: {}, core: {})",
                conversationId, pendingTurns.size(), context.recentTurns().size(), context.coreMemories().size());

        List<MemoryCandidate> candidates = candidateExtractor.extract(context, pendingTurns);
        for (MemoryCandidate candidate : candidates) {
            processCandidate(candidate, speakerToUserId, defaultOwnerId);
        }

        bufferRepository.markProcessed(pendingIds);
        boolean hasMore = bufferRepository.hasUnprocessed(conversationId);
        log.info("Zakończono ekstrakcję pamięci dla sesji '{}' (przetworzono tur: {}, kandydatów: {}, kolejne oczekujące: {})",
                conversationId, pendingIds.size(), candidates.size(), hasMore);
        return hasMore;
    }

    private void processCandidate(
            MemoryCandidate candidate,
            Map<String, UUID> speakerToUserId,
            UUID defaultOwnerId
    ) {
        if (candidate == null || candidate.intent() == null
                || candidate.content() == null || candidate.content().isBlank()) {
            return;
        }

        UUID ownerUserId = resolveOwnerUserId(candidate.speakerName(), speakerToUserId, defaultOwnerId);
        String subject = candidate.subject() != null ? candidate.subject().trim() : "";
        String textToEmbed = subject.isEmpty()
                ? candidate.content().trim()
                : subject + ": " + candidate.content().trim();

        float[] embedding = embeddingModel.embed(textToEmbed);
        List<ScoredMemory> neighbors = memoryRepository.searchSimilar(
                ownerUserId, embedding, NEIGHBOR_MAX_DISTANCE, NEIGHBOR_LIMIT
        );

        if (neighbors.isEmpty()) {
            if (candidate.intent() == CandidateIntent.UPSERT && !subject.isEmpty()) {
                mutationService.insertNew(ownerUserId, candidate, embedding);
            }
            return;
        }

        ReconciliationDecision decision = reconciler.reconcile(candidate, neighbors);
        mutationService.applyDecision(ownerUserId, candidate, decision);
    }

    private Map<String, UUID> buildSpeakerMap(List<ConversationTurn> turns) {
        Map<String, UUID> map = new LinkedHashMap<>();
        for (ConversationTurn turn : turns) {
            if (turn.speakerName() != null) {
                map.put(turn.speakerName().trim().toLowerCase(Locale.ROOT), turn.userId());
            }
        }
        return map;
    }

    private UUID resolveOwnerUserId(String speakerName, Map<String, UUID> speakerToUserId, UUID fallback) {
        if (speakerName == null || speakerName.isBlank()) {
            return fallback;
        }
        return speakerToUserId.getOrDefault(speakerName.trim().toLowerCase(Locale.ROOT), fallback);
    }
}