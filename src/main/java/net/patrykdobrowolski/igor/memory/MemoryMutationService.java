package net.patrykdobrowolski.igor.memory;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.patrykdobrowolski.igor.memory.dto.MemoryCandidate;
import net.patrykdobrowolski.igor.memory.dto.ReconciliationAction;
import net.patrykdobrowolski.igor.memory.dto.ReconciliationDecision;
import net.patrykdobrowolski.igor.model.Memory;
import net.patrykdobrowolski.igor.model.MemoryScope;
import net.patrykdobrowolski.igor.model.MemoryStatus;
import net.patrykdobrowolski.igor.port.MemoryRepository;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class MemoryMutationService {

    private final MemoryRepository memoryRepository;
    private final EmbeddingModel embeddingModel;

    @Transactional
    public void insertNew(UUID ownerUserId, MemoryCandidate candidate, float[] precomputedEmbedding) {
        ResolvedPayload payload = resolveFromCandidate(candidate);
        Memory memory = buildActiveMemory(ownerUserId, payload);
        memoryRepository.save(memory, precomputedEmbedding);

        log.info("Ekstraktor zapisał nowe wspomnienie {} (scope={}, core={}): [{}] {}",
                memory.id(), payload.scope(), payload.isCore(), payload.subject(), payload.content());
    }

    @Transactional
    public void applyDecision(UUID ownerUserId, MemoryCandidate candidate, ReconciliationDecision decision) {
        if (decision == null || decision.action() == null || decision.action() == ReconciliationAction.IGNORE) {
            log.debug("Rekoncyliacja zdecydowała IGNORE dla kandydata: [{}] {}", candidate.subject(), candidate.content());
            return;
        }

        List<Memory> validTargets = resolveValidTargets(ownerUserId, decision.targetIds());
        if (decision.action() == ReconciliationAction.FORGET) {
            forgetTargets(validTargets);
            return;
        }

        ResolvedPayload payload = resolveFromDecision(candidate, decision);
        if (payload == null) {
            log.warn("Pominięto decyzję {} — puste subject lub content", decision.action());
            return;
        }

        if (isNoOpMerge(decision.action(), validTargets, payload)) {
            log.debug("Pominięto no-op MERGE (identyczna treść i metadane jak rekord {}): [{}] {}",
                    validTargets.getFirst().id(), payload.subject(), payload.content());
            return;
        }

        saveAndSupersedeIfNeeded(ownerUserId, decision.action(), validTargets, payload);
    }

    private void forgetTargets(List<Memory> targets) {
        for (Memory target : targets) {
            memoryRepository.markSuperseded(target.id(), null);
            log.info("Ekstraktor zapomniał wspomnienie {}: [{}] {}",
                    target.id(), target.subject(), target.content());
        }
    }

    private void saveAndSupersedeIfNeeded(
            UUID ownerUserId,
            ReconciliationAction action,
            List<Memory> validTargets,
            ResolvedPayload payload
    ) {
        float[] embedding = embeddingModel.embed(payload.subject() + ": " + payload.content());
        Memory newMemory = buildActiveMemory(ownerUserId, payload);
        memoryRepository.save(newMemory, embedding);

        boolean shouldSupersede = action == ReconciliationAction.MERGE || action == ReconciliationAction.SUPERSEDE;
        if (shouldSupersede) {
            for (Memory target : validTargets) {
                memoryRepository.markSuperseded(target.id(), newMemory.id());
            }
        }

        log.info("Ekstraktor wykonał {} -> nowe ID: {} (zastąpiono: {}): [{}] {}",
                action,
                newMemory.id(),
                shouldSupersede ? validTargets.stream().map(Memory::id).toList() : List.of(),
                payload.subject(),
                payload.content());
    }

    private boolean isNoOpMerge(ReconciliationAction action, List<Memory> validTargets, ResolvedPayload payload) {
        if (action != ReconciliationAction.MERGE || validTargets.size() != 1) {
            return false;
        }
        Memory existing = validTargets.getFirst();
        return existing.subject().trim().equalsIgnoreCase(payload.subject())
                && existing.content().trim().equals(payload.content())
                && existing.scope() == payload.scope()
                && existing.isCore() == payload.isCore()
                && Objects.equals(existing.expiresAt(), payload.expiresAt());
    }

    private List<Memory> resolveValidTargets(UUID ownerUserId, List<String> rawTargetIds) {
        if (rawTargetIds == null || rawTargetIds.isEmpty()) {
            return List.of();
        }
        List<Memory> result = new ArrayList<>();
        for (String rawId : rawTargetIds) {
            if (rawId == null || rawId.isBlank()) {
                continue;
            }
            try {
                UUID id = UUID.fromString(rawId.trim());
                memoryRepository.findById(id)
                        .filter(m -> m.status() == MemoryStatus.ACTIVE)
                        .filter(m -> canModify(ownerUserId, m))
                        .ifPresent(result::add);
            } catch (IllegalArgumentException e) {
                log.warn("Ekstraktor zwrócił nieprawidłowe UUID w targetIds: '{}'", rawId);
            }
        }
        return result;
    }

    private ResolvedPayload resolveFromCandidate(MemoryCandidate candidate) {
        return new ResolvedPayload(
                candidate.subject().trim(),
                candidate.content().trim(),
                candidate.scope() != null ? candidate.scope() : MemoryScope.USER_PRIVATE,
                Boolean.TRUE.equals(candidate.isCore()),
                parseFutureExpiresAt(candidate.expiresAtIso())
        );
    }

    private ResolvedPayload resolveFromDecision(MemoryCandidate candidate, ReconciliationDecision decision) {
        String subject = firstNonBlank(decision.finalSubject(), candidate.subject());
        String content = firstNonBlank(decision.finalContent(), candidate.content());
        if (subject == null || content == null) {
            return null;
        }
        MemoryScope scope = decision.finalScope() != null
                ? decision.finalScope()
                : (candidate.scope() != null ? candidate.scope() : MemoryScope.USER_PRIVATE);
        boolean isCore = decision.isCore() != null
                ? decision.isCore()
                : Boolean.TRUE.equals(candidate.isCore());
        Instant expiresAt = parseFutureExpiresAt(
                decision.expiresAtIso() != null ? decision.expiresAtIso() : candidate.expiresAtIso()
        );
        return new ResolvedPayload(subject, content, scope, isCore, expiresAt);
    }

    private boolean canModify(UUID ownerUserId, Memory memory) {
        return memory.scope() == MemoryScope.HOUSEHOLD || memory.ownerUserId().equals(ownerUserId);
    }

    private Memory buildActiveMemory(UUID ownerUserId, ResolvedPayload payload) {
        Instant now = Instant.now();
        return new Memory(
                UUID.randomUUID(),
                payload.scope(),
                ownerUserId,
                payload.subject(),
                payload.content(),
                payload.isCore(),
                MemoryStatus.ACTIVE,
                null,
                payload.expiresAt(),
                now,
                now
        );
    }

    private Instant parseFutureExpiresAt(String iso) {
        if (iso == null || iso.isBlank()) {
            return null;
        }
        try {
            Instant parsed = OffsetDateTime.parse(iso.trim()).toInstant();
            return parsed.isAfter(Instant.now()) ? parsed : null;
        } catch (DateTimeParseException e) {
            log.debug("Ignoruję niepoprawną datę wygaśnięcia z ekstraktora: '{}'", iso);
            return null;
        }
    }

    private String firstNonBlank(String primary, String fallback) {
        if (primary != null && !primary.isBlank()) {
            return primary.trim();
        }
        if (fallback != null && !fallback.isBlank()) {
            return fallback.trim();
        }
        return null;
    }

    private record ResolvedPayload(
            String subject,
            String content,
            MemoryScope scope,
            boolean isCore,
            Instant expiresAt
    ) {
    }
}