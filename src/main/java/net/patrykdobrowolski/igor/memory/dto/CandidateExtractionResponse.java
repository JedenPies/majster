package net.patrykdobrowolski.igor.memory.dto;

import java.util.List;

public record CandidateExtractionResponse(
        List<MemoryCandidate> candidates
) {
}