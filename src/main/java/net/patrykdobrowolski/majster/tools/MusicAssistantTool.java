package net.patrykdobrowolski.majster.tools;

import net.patrykdobrowolski.majster.adapter.musicassistant.ApiRequestDto;
import net.patrykdobrowolski.majster.adapter.musicassistant.MediaType;
import net.patrykdobrowolski.majster.adapter.musicassistant.Player;
import net.patrykdobrowolski.majster.adapter.musicassistant.MusicAssistantClient;
import net.patrykdobrowolski.majster.adapter.musicassistant.MusicAssistantService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class MusicAssistantTool implements AITool {

    private static final Logger log = LoggerFactory.getLogger(MusicAssistantTool.class);

    private final ObjectMapper objectMapper = new ObjectMapper();

    private final RestClient restClient;
    private final String token;

    private final MusicAssistantService service;

    private final MusicAssistantClient musicAssistantClient;

    public MusicAssistantTool(
            RestClient.Builder restClientBuilder,
            @Value("${music-assistant.base-url}") String baseUrl,
            @Value("${music-assistant.token:}") String token,
            MusicAssistantService service, MusicAssistantClient musicAssistantClient) {
        this.token = token;
        this.service = service;
        this.musicAssistantClient = musicAssistantClient;
        this.restClient = restClientBuilder
                .baseUrl(baseUrl)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, org.springframework.http.MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    @Tool(description = """
            Lists available Music Assistant players/speakers, their IDs, and current playback state.
            Call this first when you need a player_id or queue_id.
            """)
    public List<Player> listPlayers() {
        return service.listPlayers();
    }

    @Tool(description = """
            Searches the Music Assistant library and connected providers for tracks, albums,
            artists, playlists, or podcasts matching the query.
            """)
    public String searchMedia(
            @ToolParam(description = "Search query, e.g. artist, song title, or playlist name") String query,
            @ToolParam(description = "Genres you want to search") List<MediaType> mediaTypes) {
        return service.musicSearch(query, mediaTypes);

    }
//        ApiRequestDto request = ApiRequestDto.builder()
//                .command("music/search")
//                .arg("search_query", query)
//                .build();
//        Object result = musicAssistantClient.sendApiCommand(request);
//        log.info("Wyszukiwanie w Music Assistant: {}", query);
//        return objectMapper.writeValueAsString(result);
//    }

    @Tool(description = """
            Plays or queues media on a specific Music Assistant player/queue.
            Supports option values like 'play', 'replace', or 'add'.
            """)
    public String playMedia(
            @ToolParam(description = "Target queue_id or player_id") String queueId,
            @ToolParam(description = "Media URI or item reference returned by search") String mediaUri,
            @ToolParam(description = "Queue option: 'play', 'replace', or 'add' (optional, defaults to 'play')", required = false) String option) {
        String effectiveOption = (option == null || option.isBlank()) ? "play" : option.trim();
        log.info("Odtwarzanie w Music Assistant na queueId={}, media={}, option={}", queueId, mediaUri, effectiveOption);

        return sendCommand("player_queues/play_media", Map.of(
                "queue_id", queueId,
                "media", mediaUri,
                "option", effectiveOption
        ));
    }

    @Tool(description = """
        Returns what track or media item is currently playing across Music Assistant queues
        (or for a specific queue_id/player_id if provided), including playback state and elapsed/duration info.
        """)
    public String getNowPlaying(
            @ToolParam(description = "Optional queue_id or player_id to filter by; if omitted, returns active queues", required = false) String queueId) {
        log.info("Pobieranie aktualnie granego utworu z Music Assistant (queueId={})", queueId);

        String rawResponse = sendCommand("player_queues/all", Map.of());
        if (queueId == null || queueId.isBlank()) {
            return rawResponse;
        }

        try {
            JsonNode root = objectMapper.readTree(rawResponse);
            JsonNode result = root.has("result") ? root.get("result") : root;
            if (result.isArray()) {
                for (JsonNode queue : result) {
                    String id = queue.path("queue_id").asText("");
                    if (queueId.equals(id)) {
                        String filtered = queue.toPrettyString();
                        return filtered.length() > 12_000
                                ? filtered.substring(0, 12_000) + "\n\n[...odpowiedź przycięta...]"
                                : filtered;
                    }
                }
                return "Nie znaleziono kolejki o ID '" + queueId + "'. Dostępne kolejki:\n" + rawResponse;
            }
            return rawResponse;
        } catch (Exception e) {
            log.debug("Zwracam surową odpowiedź player_queues/all z powodu błędu parsowania: {}", e.getMessage());
            return rawResponse;
        }
    }

    private String sendCommand(String command, Map<String, Object> args) {


        if (token == null || token.isBlank()) {
            return "Błąd konfiguracji: brak MUSIC_ASSISTANT_TOKEN.";
        }

        try {
            log.debug("Sending command: {}", command);
            Map<String, Object> payload = Map.of(
                    "message_id", UUID.randomUUID().toString(),
                    "command", command,
                    "args", args
            );

            JsonNode response = restClient.post()
                    .uri("/api")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .body(payload)
                    .retrieve()
                    .body(JsonNode.class);

            if (response == null) {
                return "Brak odpowiedzi z Music Assistant.";
            }

            String raw = response.toPrettyString();
            return raw.length() > 12_000
                    ? raw.substring(0, 12_000) + "\n\n[...odpowiedź przycięta...]"
                    : raw;
        } catch (Exception e) {
            log.warn("Błąd komunikacji z Music Assistant (komenda {}): {}", command, e.getMessage());
            return "Nie udało się wykonać komendy '" + command + "' w Music Assistant: " + e.getMessage();
        }
    }
}