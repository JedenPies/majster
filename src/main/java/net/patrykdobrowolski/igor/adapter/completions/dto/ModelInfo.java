package net.patrykdobrowolski.igor.adapter.completions.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ModelInfo(
        String id,
        String object,
        long created,
        @JsonProperty("owned_by") String ownedBy
) {
}
