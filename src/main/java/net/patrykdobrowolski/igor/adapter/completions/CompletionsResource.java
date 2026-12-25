package net.patrykdobrowolski.igor.adapter.completions;

import lombok.RequiredArgsConstructor;
import net.patrykdobrowolski.igor.adapter.completions.dto.ChatCompletionChoice;
import net.patrykdobrowolski.igor.adapter.completions.dto.ChatCompletionRequest;
import net.patrykdobrowolski.igor.adapter.completions.dto.ChatCompletionResponse;
import net.patrykdobrowolski.igor.adapter.completions.dto.ChatMessage;
import net.patrykdobrowolski.igor.adapter.completions.dto.ModelInfo;
import net.patrykdobrowolski.igor.adapter.completions.dto.ModelListResponse;
import net.patrykdobrowolski.igor.model.UnauthorizedException;
import net.patrykdobrowolski.igor.model.AppUser;
import net.patrykdobrowolski.igor.port.AuthorizationService;
import net.patrykdobrowolski.igor.port.OrchestratorService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/completions/v1")
@RequiredArgsConstructor
public class CompletionsResource {

    private static final String DEFAULT_MODEL_ID = "igor";
    private static final long MODEL_CREATED_AT = 1765045600L;

    private static final String BEARER_PREFIX = "Bearer ";

    private final OrchestratorService orchestratorService;
    private final AuthorizationService authorizationService;

    @GetMapping("/models")
    public ModelListResponse listModels(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) throws UnauthorizedException {

        validateToken(authorization);

        ModelInfo igor = new ModelInfo(
                DEFAULT_MODEL_ID,
                "model",
                MODEL_CREATED_AT,
                "igor"
        );
        return new ModelListResponse("list", List.of(igor));
    }

    @GetMapping("/models/{modelId}")
    public ModelInfo getModel(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String modelId) throws UnauthorizedException {

        validateToken(authorization);

        if (!DEFAULT_MODEL_ID.equals(modelId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown model: " + modelId);
        }

        return new ModelInfo(
                DEFAULT_MODEL_ID,
                "model",
                MODEL_CREATED_AT,
                "igor"
        );
    }

    @PostMapping("/chat/completions")
    public ResponseEntity<?> createChatCompletion(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestBody ChatCompletionRequest request) throws UnauthorizedException {

        AppUser caller = validateToken(authorization);

        if (Boolean.TRUE.equals(request.stream())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Streaming (stream=true) is not supported yet. Set stream=false."));
        }

        String userPrompt = extractLastUserMessage(request.messages());
        if (userPrompt == null || userPrompt.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No user message found in messages");
        }

        String requestedModel = (request.model() != null && !request.model().isBlank())
                ? request.model()
                : DEFAULT_MODEL_ID;

        String replyContent = orchestratorService.processMessage("REST", userPrompt, caller);

        ChatCompletionResponse response = new ChatCompletionResponse(
                "chatcmpl-" + UUID.randomUUID(),
                "chat.completion",
                Instant.now().getEpochSecond(),
                requestedModel,
                List.of(new ChatCompletionChoice(
                        0,
                        new ChatMessage("assistant", replyContent),
                        "stop"
                ))
        );

        return ResponseEntity.ok(response);
    }

    private AppUser validateToken(String authorization) throws UnauthorizedException {
        if (authorization == null || authorization.length() <= BEARER_PREFIX.length()
                || !authorization.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or missing Bearer token");
        }
        String rawToken = authorization.substring(BEARER_PREFIX.length()).trim();
        return authorizationService.validateToken(rawToken);
    }

    private String extractLastUserMessage(List<ChatMessage> messages) {
        if (messages == null || messages.isEmpty()) {
            return null;
        }
        for (int i = messages.size() - 1; i >= 0; i--) {
            ChatMessage msg = messages.get(i);
            if ("user".equalsIgnoreCase(msg.role()) && msg.content() != null && !msg.content().isBlank()) {
                return msg.content();
            }
        }
        return null;
    }

}
