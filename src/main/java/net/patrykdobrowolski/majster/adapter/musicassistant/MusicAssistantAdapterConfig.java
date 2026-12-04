package net.patrykdobrowolski.majster.adapter.musicassistant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientHttpServiceGroupConfigurer;
import org.springframework.web.service.registry.HttpServiceGroupConfigurer;
import org.springframework.web.service.registry.ImportHttpServices;

@Configuration
@ImportHttpServices(group = "music_assistant", types = MusicAssistantClient.class)
public class MusicAssistantAdapterConfig {

    @Bean
    public RestClientHttpServiceGroupConfigurer musicAssistantGroupConfigurer(
            @Value("${music-assistant.token:}") String token) {

        return groups -> groups
                .filterByName("music_assistant")
                .forEachClient((group, builder) ->
                        builder.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                );
    }
}
