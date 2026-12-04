package net.patrykdobrowolski.majster.adapter.musicassistant;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class MusicAssistantService {

    private final MusicAssistantClient client;

    public List<Player> listPlayers() {
        ApiRequestDto request = ApiRequestDto.builder()
                .command("players/all")
                .build();
        log.info("Request: {}", request);
        List<Player> result = client.listPlayers(request);
        log.info("Response: {}", result);
        return result;
    }

    public String musicSearch(String query, List<MediaType> mediaTypes) {
        ApiRequestDto request = ApiRequestDto.builder()
                .command("music/search")
                .arg("search_query", query)
                .arg("media_types", mediaTypes)
                .build();
        log.info("Request: {}", request);
        String result = client.sendApiCommand(request);
        log.info("Response: {}", result);
        return result;
    }
}
