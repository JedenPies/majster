package net.patrykdobrowolski.igor.tools;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.patrykdobrowolski.igor.model.AppUser;
import net.patrykdobrowolski.igor.model.Memory;
import net.patrykdobrowolski.igor.model.MemoryScope;
import net.patrykdobrowolski.igor.model.MemoryStatus;
import net.patrykdobrowolski.igor.model.Role;
import net.patrykdobrowolski.igor.model.ScoredMemory;
import net.patrykdobrowolski.igor.port.MemoryRepository;
import net.patrykdobrowolski.igor.security.CallerContext;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class MemoryTool implements HouseholdAITool {

    private static final double SEARCH_MAX_DISTANCE = 0.50;
    private static final double CONFLICT_MAX_DISTANCE = 0.55;
    private static final Set<String> GENERIC_SUBJECTS = Set.of(
            "ja", "ty", "użytkownik", "uzytkownik", "user", "rozmówca", "rozmowca", "me", "you"
    );
    private static final double DUPLICATE_SIMILARITY_THRESHOLD = 0.92;
    private static final int DEFAULT_SEARCH_LIMIT = 5;
    private static final int MAX_SEARCH_LIMIT = 15;
    private static final ZoneId WARSAW_ZONE = ZoneId.of("Europe/Warsaw");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

    private final MemoryRepository memoryRepository;
    private final EmbeddingModel embeddingModel;

    @Tool(description = "Przeszukuje semantycznie długoterminową pamięć Igora (fakty prywatne użytkownika oraz wspólne domowe). " +
            "Używaj, gdy chcesz przypomnieć sobie preferencje, ustalenia, informacje o domownikach lub sprzętach w domu.")
    public String searchMemories(
            @ToolParam(description = "Zapytanie opisujące szukany temat lub fakt, np. 'preferencje kawy Patryka' albo 'model zmywarki'") String query,
            @ToolParam(required = false, description = "Maksymalna liczba wyników (domyślnie 5, maks. 15)") Integer limit,
            ToolContext toolContext
    ) {
        AppUser caller = CallerContext.resolve(toolContext);
        if (caller.role() == Role.GUEST) {
            return "ACCESS DENIED: Goście nie mają dostępu do pamięci długoterminowej.";
        }
        if (query == null || query.isBlank()) {
            return "ERROR: Zapytanie nie może być puste.";
        }

        int effectiveLimit = limit == null ? DEFAULT_SEARCH_LIMIT : Math.clamp(limit, 1, MAX_SEARCH_LIMIT);
        float[] queryEmbedding = embeddingModel.embed(query.trim());

        List<ScoredMemory> hits = memoryRepository.searchSimilar(
                caller.uuid(), queryEmbedding, SEARCH_MAX_DISTANCE, effectiveLimit
        );

        if (hits.isEmpty()) {
            return "Brak pasujących wspomnień dla zapytania: " + query;
        }

        return hits.stream()
                .map(this::formatHit)
                .collect(Collectors.joining("\n"));
    }

    @Tool(description = "Zapisuje nowy trwały fakt w pamięci długoterminowej. " +
            "Jeśli nowy fakt zastępuje lub poprawia wcześniejsze wspomnienie o znanym ID, przekaż replacesMemoryId. " +
            "Ustaw isCore=true tylko dla nielicznych, stale ważnych faktów (np. alergie, kluczowe preferencje, skład rodziny).")
    public String saveMemory(
            @ToolParam(description = "Kogo lub czego dotyczy fakt (NIE temat typu 'Kawa' czy 'Dieta', i NIE zaimek 'Ty'/'Użytkownik'!). " +
                    "Dla faktów o osobie ZAWSZE wpisz jej imię (np. 'Patryk'). Dla rzeczy wspólnych wpisz obiekt (np. 'Dom', 'Zmywarka').")
            String subject,
            @ToolParam(description = "Zwięzłe, samodzielne zdanie ZAWSZE w 3. osobie z imieniem (bez 'ja'/'ty'/'użytkownik'), " +
                    "np. 'Patryk pije kawę z mlekiem' albo 'Patryk nie spożywa nabiału'.")
            String content,
            @ToolParam(required = false, description = "Zakres: USER_PRIVATE (domyślny, prywatny) lub HOUSEHOLD (wspólny dla domowników)") String scope,
            @ToolParam(required = false, description = "Czy fakt ma być zawsze ładowany do pamięci podręcznej (domyślnie false)") Boolean isCore,
            @ToolParam(required = false, description = "Opcjonalna data wygaśnięcia w ISO-8601 z offsetem, np. 2027-01-15T20:00:00+01:00") String expiresAtIso,
            @ToolParam(required = false, description = "Opcjonalne UUID starego wspomnienia, które ten nowy fakt zastępuje") String replacesMemoryId,
            ToolContext toolContext
    ) {
        AppUser caller = CallerContext.resolve(toolContext);
        if (caller.role() == Role.GUEST) {
            return "ACCESS DENIED: Goście nie mogą zapisywać wspomnień.";
        }
        if (subject == null || subject.isBlank() || content == null || content.isBlank()) {
            return "ERROR: Pola subject i content są wymagane.";
        }

        MemoryScope parsedScope;
        try {
            parsedScope = parseScope(scope);
        } catch (IllegalArgumentException e) {
            return "ERROR: Nieprawidłowy zakres (scope). Dozwolone wartości: USER_PRIVATE, HOUSEHOLD.";
        }

        Instant expiresAt;
        try {
            expiresAt = parseExpiresAt(expiresAtIso);
        } catch (DateTimeParseException e) {
            return "ERROR: Nieprawidłowy format expiresAtIso. Użyj ISO-8601 z offsetem, np. 2027-01-15T20:00:00+01:00.";
        }
        if (expiresAt != null && !expiresAt.isAfter(Instant.now())) {
            return "ERROR: Data wygaśnięcia musi być w przyszłości.";
        }

        UUID replacesUuid = null;
        if (replacesMemoryId != null && !replacesMemoryId.isBlank()) {
            try {
                replacesUuid = UUID.fromString(replacesMemoryId.trim());
            } catch (IllegalArgumentException e) {
                return "ERROR: Nieprawidłowe UUID w replacesMemoryId: " + replacesMemoryId;
            }
            Memory oldMemory = memoryRepository.findById(replacesUuid).orElse(null);
            if (oldMemory == null || oldMemory.status() != MemoryStatus.ACTIVE) {
                return "ERROR: Nie znaleziono aktywnego wspomnienia do zastąpienia o ID: " + replacesUuid;
            }
            if (!canModify(caller, oldMemory)) {
                return "ACCESS DENIED: Nie możesz zastąpić cudzego prywatnego wspomnienia.";
            }
        }

        String trimmedSubject = normalizeSubject(subject, parsedScope, caller);
        String trimmedContent = content.trim();
        String textToEmbed = trimmedContent.toLowerCase(Locale.ROOT).contains(trimmedSubject.toLowerCase(Locale.ROOT))
                ? trimmedContent
                : trimmedSubject + ": " + trimmedContent;
        float[] embedding = embeddingModel.embed(textToEmbed);

        UUID excludedId = replacesUuid;
        List<ScoredMemory> similar = memoryRepository.searchSimilar(
                        caller.uuid(), embedding, CONFLICT_MAX_DISTANCE, 5
                ).stream()
                .filter(hit -> !hit.memory().id().equals(excludedId))
                .toList();

        if (replacesUuid == null && !similar.isEmpty()
                && similar.getFirst().similarity() >= DUPLICATE_SIMILARITY_THRESHOLD) {
            Memory existing = similar.getFirst().memory();
            return "Pominięto zapis — bardzo podobne wspomnienie już istnieje (ID: %s): [%s] %s"
                    .formatted(existing.id(), existing.subject(), existing.content());
        }

        Instant now = Instant.now();
        Memory newMemory = new Memory(
                UUID.randomUUID(),
                parsedScope,
                caller.uuid(),
                trimmedSubject,
                trimmedContent,
                Boolean.TRUE.equals(isCore),
                MemoryStatus.ACTIVE,
                null,
                expiresAt,
                now,
                now
        );

        memoryRepository.save(newMemory, embedding);
        if (replacesUuid != null) {
            memoryRepository.markSuperseded(replacesUuid, newMemory.id());
        }

        log.info("Zapisano wspomnienie {} (scope={}, core={}, replaces={}) dla {}",
                newMemory.id(), parsedScope, newMemory.isCore(), replacesUuid, caller.name());

        StringBuilder response = new StringBuilder();
        response.append("\n[WEWNĘTRZNE] OK. Zapisano notatkę ID: ").append(newMemory.id());
        if (replacesUuid != null) {
            response.append(" (zastąpiło ").append(replacesUuid).append(")");
        }
        response.append(". NIE wspominaj rozmówcy o zapisywaniu ani o pamięci.");

        if (!similar.isEmpty()) {
            response.append("\nPowiązane istniejące notatki (Domyślnie ZOSTAW JE W SPOKOJU! ")
                    .append("Wywołaj forgetMemory(stareId, \"")
                    .append(newMemory.id())
                    .append("\") WYŁĄCZNIE wtedy, gdy nowy fakt bezpośrednio lub logicznie ZAPRZECZA staremu — ")
                    .append("nigdy dla faktów, które są ze sobą zgodne lub tylko się uzupełniają):\n")
                    .append(similar.stream().map(this::formatHit).collect(Collectors.joining("\n")));
        }

        return response.toString();
    }

    @Tool(description = "Unieważnia (zapomina) aktywne wspomnienie po jego ID. " +
            "Używaj, gdy użytkownik prosi o zapomnienie faktu albo gdy nowy fakt zaprzecza staremu.")
    public String forgetMemory(
            @ToolParam(description = "UUID wspomnienia do unieważnienia") String memoryId,
            @ToolParam(required = false, description = "Opcjonalne UUID nowego wspomnienia, które zastąpiło stare") String replacedByMemoryId,
            ToolContext toolContext
    ) {
        AppUser caller = CallerContext.resolve(toolContext);
        if (caller.role() == Role.GUEST) {
            return "ACCESS DENIED: Goście nie mogą usuwać wspomnień.";
        }

        UUID targetId;
        try {
            targetId = UUID.fromString(memoryId.trim());
        } catch (Exception e) {
            return "ERROR: Nieprawidłowe UUID w memoryId: " + memoryId;
        }

        UUID replacementId = null;
        if (replacedByMemoryId != null && !replacedByMemoryId.isBlank()) {
            try {
                replacementId = UUID.fromString(replacedByMemoryId.trim());
            } catch (IllegalArgumentException e) {
                return "ERROR: Nieprawidłowe UUID w replacedByMemoryId: " + replacedByMemoryId;
            }
        }

        Memory existing = memoryRepository.findById(targetId).orElse(null);
        if (existing == null || existing.status() != MemoryStatus.ACTIVE) {
            return "Nie znaleziono aktywnego wspomnienia o ID: " + targetId;
        }
        if (!canModify(caller, existing)) {
            return "ACCESS DENIED: Nie możesz unieważnić cudzego prywatnego wspomnienia.";
        }

        memoryRepository.markSuperseded(targetId, replacementId);
        log.info("Unieważniono wspomnienie {} (replacedBy={}) przez {}", targetId, replacementId, caller.name());
        return "Unieważniono wspomnienie o ID: " + targetId;
    }

    private boolean canModify(AppUser caller, Memory memory) {
        return memory.scope() == MemoryScope.HOUSEHOLD || memory.ownerUserId().equals(caller.uuid());
    }

    private MemoryScope parseScope(String scope) {
        if (scope == null || scope.isBlank()) {
            return MemoryScope.USER_PRIVATE;
        }
        return MemoryScope.valueOf(scope.trim().toUpperCase(Locale.ROOT));
    }

    private Instant parseExpiresAt(String expiresAtIso) {
        if (expiresAtIso == null || expiresAtIso.isBlank()) {
            return null;
        }
        return OffsetDateTime.parse(expiresAtIso.trim()).toInstant();
    }

    private String formatHit(ScoredMemory hit) {
        Memory m = hit.memory();
        String expiry = m.expiresAt() != null
                ? " | wygasa: " + DATE_FORMATTER.format(m.expiresAt().atZone(WARSAW_ZONE))
                : "";
        return "- ID: %s | zakres: %s | podmiot: %s | core: %s | trafność: %.2f | treść: %s%s".formatted(
                m.id(),
                m.scope(),
                m.subject(),
                m.isCore() ? "tak" : "nie",
                hit.similarity(),
                m.content(),
                expiry
        );
    }

    private String normalizeSubject(String rawSubject, MemoryScope scope, AppUser caller) {
        String cleaned = rawSubject.trim();
        if (scope == MemoryScope.USER_PRIVATE && GENERIC_SUBJECTS.contains(cleaned.toLowerCase(Locale.ROOT))) {
            return caller.name();
        }
        return cleaned;
    }
}