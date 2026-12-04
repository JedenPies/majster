package net.patrykdobrowolski.majster.adapter.musicassistant;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

import java.util.List;

@Value
@Builder
@Jacksonized
@JsonIgnoreProperties(ignoreUnknown = true)
public class Player {

    @JsonProperty("player_id")
    String playerId;

    @JsonProperty("name")
    String name;

    @JsonProperty("display_name")
    String displayName;

    @JsonProperty("provider")
    String provider;

    @JsonProperty("type")
    String type;

    @JsonProperty("available")
    boolean available;

    @JsonProperty("enabled")
    boolean enabled;

    @JsonProperty("hide_in_ui")
    boolean hideInUi;

    @JsonProperty("playback_state")
    @JsonAlias("state")
    String playbackState;

    @JsonProperty("volume_level")
    Integer volumeLevel;

    @JsonProperty("volume_muted")
    boolean volumeMuted;

    @JsonProperty("active_source")
    String activeSource;

    @JsonProperty("group_members")
    List<String> groupMembers;

    @JsonProperty("synced_to")
    String syncedTo;

    @JsonProperty("device_info")
    DeviceInfo deviceInfo;

    @JsonProperty("current_media")
    CurrentMedia currentMedia;

    @Value
    @Builder
    @Jacksonized
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class DeviceInfo {

        @JsonProperty("model")
        String model;

        @JsonProperty("manufacturer")
        String manufacturer;
    }

    @Value
    @Builder
    @Jacksonized
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CurrentMedia {

        @JsonProperty("uri")
        String uri;

        @JsonProperty("title")
        String title;

        @JsonProperty("artist")
        String artist;

        @JsonProperty("album")
        String album;
    }
}