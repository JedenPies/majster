package net.patrykdobrowolski.igor.adapter.discord;

import net.dv8tion.jda.api.entities.Message;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DiscordMessageUtilsTest {

    private static final int MAX = DiscordMessageUtils.MAX_MESSAGE_LENGTH;

    @Nested
    class Split {

        @ParameterizedTest
        @NullAndEmptySource
        void shouldReturnEmptyListForNullOrEmptyText(String text) {
            assertThat(DiscordMessageUtils.split(text)).isEmpty();
        }

        @Test
        void shouldReturnSingleChunkForShortText() {
            assertThat(DiscordMessageUtils.split("Cześć!")).containsExactly("Cześć!");
        }

        @Test
        void shouldReturnSingleChunkForTextOfExactlyMaxLength() {
            String text = "a".repeat(MAX);

            assertThat(DiscordMessageUtils.split(text)).containsExactly(text);
        }

        @Test
        void shouldSplitTextLongerThanMaxLength() {
            String text = "a".repeat(MAX + 1);

            List<String> chunks = DiscordMessageUtils.split(text);

            assertThat(chunks).hasSize(2);
            assertThat(chunks).allSatisfy(chunk -> assertThat(chunk.length()).isLessThanOrEqualTo(MAX));
            assertThat(String.join("", chunks)).isEqualTo(text);
        }

        @Test
        void shouldNotProduceChunkLongerThanMaxWhenNewlineIsExactlyAtBoundary() {
            // znak nowej linii na indeksie == MAX (pierwszy znak po pełnym fragmencie)
            String text = "a".repeat(MAX) + "\n" + "b".repeat(10);

            List<String> chunks = DiscordMessageUtils.split(text);

            assertThat(chunks).allSatisfy(chunk -> assertThat(chunk.length()).isLessThanOrEqualTo(MAX));
            assertThat(String.join("", chunks)).isEqualTo(text);
        }

        @Test
        void shouldPreferSplittingAfterLastNewlineWithinLimit() {
            String firstPart = "a".repeat(1500) + "\n";
            String secondPart = "b".repeat(1000);

            List<String> chunks = DiscordMessageUtils.split(firstPart + secondPart);

            assertThat(chunks).containsExactly(firstPart, secondPart);
        }

        @Test
        void shouldNotSplitSurrogatePairs() {
            String emoji = "\uD83D\uDE00";
            String text = "a".repeat(MAX - 1) + emoji + "b";

            List<String> chunks = DiscordMessageUtils.split(text);

            assertThat(chunks).containsExactly("a".repeat(MAX - 1), emoji + "b");
        }

        @Test
        void shouldKeepAllContentForVeryLongText() {
            StringBuilder builder = new StringBuilder();
            for (int i = 0; i < 1000; i++) {
                builder.append("linia ").append(i).append(i % 7 == 0 ? "\n" : " ");
            }
            String text = builder.toString();

            List<String> chunks = DiscordMessageUtils.split(text);

            assertThat(chunks).isNotEmpty();
            assertThat(chunks).allSatisfy(chunk -> assertThat(chunk).isNotEmpty().hasSizeLessThanOrEqualTo(MAX));
            assertThat(String.join("", chunks)).isEqualTo(text);
        }

        @Test
        void shouldRespectCustomMaxLength() {
            assertThat(DiscordMessageUtils.split("abcdefghij", 4)).containsExactly("abcd", "efgh", "ij");
        }

        @ParameterizedTest
        @ValueSource(ints = {-1, 0, 1})
        void shouldRejectTooSmallMaxLength(int maxLength) {
            assertThatThrownBy(() -> DiscordMessageUtils.split("abc", maxLength))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    class NoMentions {

        @Test
        void shouldAllowNoMentionTypes() {
            assertThat(DiscordMessageUtils.NO_MENTIONS).isEmpty();
        }

        @Test
        void shouldBeImmutable() {
            assertThatThrownBy(() -> DiscordMessageUtils.NO_MENTIONS.add(Message.MentionType.EVERYONE))
                    .isInstanceOf(UnsupportedOperationException.class);
        }
    }
}
