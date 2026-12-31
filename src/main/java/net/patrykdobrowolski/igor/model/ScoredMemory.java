package net.patrykdobrowolski.igor.model;

public record ScoredMemory(
        Memory memory,
        double similarity
) {
}