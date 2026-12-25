package net.patrykdobrowolski.igor.adapter.completions.dto;

import java.util.List;

public record ModelListResponse(
        String object,
        List<ModelInfo> data
) {
}
