package net.patrykdobrowolski.majster.adapter.musicassistant;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.RequiredArgsConstructor;
import lombok.Singular;
import lombok.With;
import lombok.extern.jackson.Jacksonized;

import java.util.Map;

@RequiredArgsConstructor
@Builder @Jacksonized
public class ApiRequestDto {

    @JsonProperty
    private final String command;
    @JsonProperty
    @Singular("arg")
    private final Map<String, Object> args;


}
