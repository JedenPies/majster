package net.patrykdobrowolski.majster.adapter.musicassistant;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.extern.jackson.Jacksonized;

@Jacksonized @Builder
public class SearchResults {

    private final List<Artist> artists;
}
