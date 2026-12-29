package net.patrykdobrowolski.igor.port;

import java.util.List;

/**
 * Rozwiązuje imię/nazwę osoby z domowników na identyfikator użytkownika Discorda.
 */
public interface DiscordRecipientResolver {

    /**
     * @return posortowana lista nazw osób, do których można wysłać DM
     */
    List<String> listRecipientNames();

    RecipientResolution resolve(String recipientName);

    record RecipientResolution(Status status, String discordUserId) {

        public enum Status {
            FOUND,
            NOT_FOUND,
            AMBIGUOUS
        }

        public static RecipientResolution found(String discordUserId) {
            return new RecipientResolution(Status.FOUND, discordUserId);
        }

        public static RecipientResolution notFound() {
            return new RecipientResolution(Status.NOT_FOUND, null);
        }

        public static RecipientResolution ambiguous() {
            return new RecipientResolution(Status.AMBIGUOUS, null);
        }
    }
}
