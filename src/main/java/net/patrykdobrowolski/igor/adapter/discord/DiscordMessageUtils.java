package net.patrykdobrowolski.igor.adapter.discord;

import net.dv8tion.jda.api.entities.Message;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Wspólne narzędzia do wysyłania wiadomości na Discorda.
 */
public final class DiscordMessageUtils {

    public static final int MAX_MESSAGE_LENGTH = 2000;

    /**
     * Pusty zbiór dozwolonych typów wzmianek - treść generowana przez LLM (lub pobrana z internetu)
     * nie może wywołać pingów typu @everyone, @here ani wzmianek użytkowników/ról.
     */
    public static final Set<Message.MentionType> NO_MENTIONS =
            Collections.unmodifiableSet(EnumSet.noneOf(Message.MentionType.class));

    private DiscordMessageUtils() {
    }

    public static List<String> split(String text) {
        return split(text, MAX_MESSAGE_LENGTH);
    }

    /**
     * Dzieli tekst na fragmenty nie dłuższe niż {@code maxLength} znaków. Preferuje cięcie po znaku nowej linii,
     * a przy twardym cięciu nie rozdziela par surrogatów (np. emoji).
     * Dla {@code null} lub pustego tekstu zwraca pustą listę.
     */
    public static List<String> split(String text, int maxLength) {
        if (maxLength < 2) {
            throw new IllegalArgumentException("maxLength must be at least 2");
        }
        if (text == null || text.isEmpty()) {
            return List.of();
        }
        if (text.length() <= maxLength) {
            return List.of(text);
        }

        List<String> chunks = new ArrayList<>();
        int start = 0;
        while (start < text.length()) {
            int end = Math.min(start + maxLength, text.length());
            if (end < text.length()) {
                // end jest wyłączny, więc ostatni znak fragmentu ma indeks end - 1
                int lastNewline = text.lastIndexOf('\n', end - 1);
                if (lastNewline > start) {
                    end = lastNewline + 1;
                } else if (Character.isHighSurrogate(text.charAt(end - 1))) {
                    end--;
                }
            }
            chunks.add(text.substring(start, end));
            start = end;
        }
        return chunks;
    }
}
