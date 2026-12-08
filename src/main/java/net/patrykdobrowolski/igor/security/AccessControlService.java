package net.patrykdobrowolski.igor.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import net.patrykdobrowolski.igor.model.AppUser;
import net.patrykdobrowolski.igor.model.Role;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
public class AccessControlService {

    private static final Set<String> ADMIN_ONLY_TOOLS = Set.of(
            "homeassistant__call_action",
            "homeassistant__render_template",
            "homeassistant__search_actions"
    );

    private static final Set<String> ADMIN_ONLY_PREFIXES = Set.of(
            "config__",
            "hassio__",
            "system_log__",
            "system_health__"
    );

    // Encje krytyczne / zablokowane nawet dla domowników (np. zamek Danalock, alarm)
    private static final Set<String> RESTRICTED_TARGETS = Set.of(
            "lock.danalock",
            "danalock",
            "zamek"
    );

    private final ObjectMapper objectMapper = new ObjectMapper();

//    public AccessControlService(ObjectMapper objectMapper) {
//        this.objectMapper = objectMapper;
//    }

    public AuthorizationDecision authorize(AppUser user, String toolName, String toolInput) {
        if (user.role() == Role.ADMIN) {
            return AuthorizationDecision.allow();
        }

        if (user.role() == Role.GUEST) {
            return AuthorizationDecision.deny("Goście nie mają dostępu do sterowania ani odczytu urządzeń domu.");
        }

        if (isAdminOnlyTool(toolName)) {
            return AuthorizationDecision.deny("Narzędzie '" + toolName + "' wymaga uprawnień administratora.");
        }

        List<String> targets = extractTargets(toolInput);
        for (String target : targets) {
            String normalized = target.toLowerCase().trim();
            if (RESTRICTED_TARGETS.stream().anyMatch(normalized::contains)) {
                return AuthorizationDecision.deny("Brak uprawnień do operacji na zasobie: " + target);
            }
        }

        return AuthorizationDecision.allow();
    }

    private boolean isAdminOnlyTool(String toolName) {
        if (ADMIN_ONLY_TOOLS.contains(toolName)) {
            return true;
        }
        return ADMIN_ONLY_PREFIXES.stream().anyMatch(toolName::startsWith);
    }

    private List<String> extractTargets(String toolInput) {
        List<String> targets = new ArrayList<>();
        if (toolInput == null || toolInput.isBlank()) {
            return targets;
        }
        try {
            JsonNode root = objectMapper.readTree(toolInput);
            // HA MCP w zależności od intencji używa entity_id, name, area lub player_id
            for (String field : List.of("entity_id", "name", "area", "player_id")) {
                JsonNode node = root.get(field);
                if (node == null || node.isNull()) {
                    continue;
                }
                if (node.isTextual()) {
                    targets.add(node.asText());
                } else if (node.isArray()) {
                    node.forEach(item -> {
                        if (item.isTextual()) {
                            targets.add(item.asText());
                        }
                    });
                }
            }
        } catch (Exception e) {
            log.warn("Nie udało się sparsować toolInput jako JSON: {}", toolInput, e);
        }
        return targets;
    }

    public record AuthorizationDecision(boolean allowed, String reason) {
        public static AuthorizationDecision allow() {
            return new AuthorizationDecision(true, null);
        }

        public static AuthorizationDecision deny(String reason) {
            return new AuthorizationDecision(false, reason);
        }
    }
}