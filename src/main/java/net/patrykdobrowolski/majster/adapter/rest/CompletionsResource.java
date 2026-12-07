package net.patrykdobrowolski.majster.adapter.rest;

import net.patrykdobrowolski.majster.orchestrator.OrchestratorService;
import net.patrykdobrowolski.majster.security.AppUser;
import net.patrykdobrowolski.majster.security.UserRepository;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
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
@RequestMapping("/v1")
public class CompletionsResource {

    private static final String DEFAULT_MODEL_ID = "igor";
    private static final long MODEL_CREATED_AT = 1765045600L;

    private final String expectedBearerToken;
    // Podmień na swój serwis / ChatClient (np. OrchestratorService)
    private final OrchestratorService orchestratorService;
    private final UserRepository userRepository;

    public CompletionsResource(
            @Value("${igor.openai-api.token:}") String expectedBearerToken,
            OrchestratorService orchestratorService, UserRepository userRepository
    ) {
        this.expectedBearerToken = expectedBearerToken;
        this.orchestratorService = orchestratorService;
        this.userRepository = userRepository;
    }

    @GetMapping("/models")
    public ModelListResponse listModels(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization
    ) {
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
            @PathVariable String modelId
    ) {
        validateToken(authorization);

        if (!DEFAULT_MODEL_ID.equals(modelId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown model: " + modelId);
        }

        return new ModelInfo(
                DEFAULT_MODEL_ID,
                "model",
                MODEL_CREATED_AT,
                "majster"
        );
    }

    @PostMapping("/chat/completions")
    public ResponseEntity<?> createChatCompletion(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestBody ChatCompletionRequest request
    ) {
        validateToken(authorization);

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

        AppUser caller = userRepository.findById(UUID.fromString("00000000-0000-0000-0000-000000000000")).orElse(null);
        // Tu wpinasz wywołanie swojego ChatClienta / OrchestratorService
        String replyContent = orchestratorService.processMessage("REST", userPrompt, caller);

//        String replyContent = "Odebrałem polecenie: \"" + userPrompt + "\". (Podłącz tutaj odpowiedź z ChatClienta).";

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

    private void validateToken(String authorization) {
        if (expectedBearerToken == null || expectedBearerToken.isBlank()) {
            return; // Tymczasowo ułatwia lokalne testy, gdy token nie jest jeszcze ustawiony
        }
        String expectedHeader = "Bearer " + expectedBearerToken;
        if (authorization == null || !expectedHeader.equals(authorization)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or missing Bearer token");
        }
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

    public record ModelInfo(
            String id,
            String object,
            long created,
            @JsonProperty("owned_by") String ownedBy
    ) {}

    public record ModelListResponse(
            String object,
            List<ModelInfo> data
    ) {}

// --- /v1/chat/completions ---

    public record ChatMessage(
            String role,
            String content
    ) {}

    public record ChatCompletionRequest(
            String model,
            List<ChatMessage> messages,
            Boolean stream,
            Double temperature
    ) {}

    public record ChatCompletionChoice(
            int index,
            ChatMessage message,
            @JsonProperty("finish_reason") String finishReason
    ) {}

    public record ChatCompletionResponse(
            String id,
            String object,
            long created,
            String model,
            List<ChatCompletionChoice> choices
    ) {}
}
