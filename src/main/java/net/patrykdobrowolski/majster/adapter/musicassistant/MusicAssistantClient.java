package net.patrykdobrowolski.majster.adapter.musicassistant;

import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.PostExchange;

import java.util.List;

public interface MusicAssistantClient {

    @PostExchange("/api")
    String sendApiCommand(@RequestBody ApiRequestDto request);

    @PostExchange("/api")
    List<Player> listPlayers(@RequestBody ApiRequestDto request);

    @PostExchange("/api")
    SearchResults search(@RequestBody ApiRequestDto request);
}
