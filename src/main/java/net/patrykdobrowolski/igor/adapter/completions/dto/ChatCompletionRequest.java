package net.patrykdobrowolski.igor.adapter.completions.dto;

import java.util.List;

public record ChatCompletionRequest(
        String model,
        List<ChatMessage> messages,
        Boolean stream,
        Double temperature
) {
}
