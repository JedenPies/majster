package net.patrykdobrowolski.igor.tools;

import net.patrykdobrowolski.igor.config.DiscordMessagingProperties;
import net.patrykdobrowolski.igor.model.AppUser;
import net.patrykdobrowolski.igor.model.Role;
import net.patrykdobrowolski.igor.port.DiscordMessageSender;
import net.patrykdobrowolski.igor.port.DiscordRecipientResolver;
import net.patrykdobrowolski.igor.port.DiscordRecipientResolver.RecipientResolution;
import net.patrykdobrowolski.igor.security.CallerContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.model.ToolContext;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DiscordMessagingToolTest {

    @Mock
    private DiscordMessageSender sender;

    @Mock
    private DiscordRecipientResolver recipientResolver;

    private DiscordMessagingTool tool;

    private final ToolContext toolContext = new ToolContext(CallerContext.asToolContextMap(
            new AppUser(UUID.randomUUID(), "Patryk", Role.ADMIN)));

    @BeforeEach
    void setUp() {
        DiscordMessagingProperties properties = new DiscordMessagingProperties(Map.of("domowy", "111", "Zakupy", "222"));
        tool = new DiscordMessagingTool(sender, properties, recipientResolver);
    }

    @Nested
    class ListDiscordTargets {

        @Test
        void shouldListRecipientsAndSortedChannels() {
            when(recipientResolver.listRecipientNames()).thenReturn(List.of("Ania", "Patryk"));

            String result = tool.listDiscordTargets();

            assertThat(result)
                    .contains("Dostępne osoby (DM): Ania, Patryk")
                    .contains("Dostępne kanały: domowy, zakupy");
        }

        @Test
        void shouldIndicateWhenNothingIsAvailable() {
            when(recipientResolver.listRecipientNames()).thenReturn(List.of());
            DiscordMessagingTool emptyTool = new DiscordMessagingTool(sender, new DiscordMessagingProperties(null), recipientResolver);

            String result = emptyTool.listDiscordTargets();

            assertThat(result)
                    .contains("Dostępne osoby (DM): (brak)")
                    .contains("Dostępne kanały: (brak)");
        }
    }

    @Nested
    class SendDirectMessage {

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        void shouldRejectBlankMessage(String message) {
            String result = tool.sendDiscordDirectMessage("Ania", message, toolContext);

            assertThat(result).startsWith("ERROR");
            verifyNoInteractions(sender, recipientResolver);
        }

        @Test
        void shouldReturnErrorForUnknownRecipient() {
            when(recipientResolver.resolve("Zenon")).thenReturn(RecipientResolution.notFound());

            String result = tool.sendDiscordDirectMessage("Zenon", "Hej", toolContext);

            assertThat(result).startsWith("ERROR").contains("Zenon").contains("listDiscordTargets");
            verifyNoInteractions(sender);
        }

        @Test
        void shouldReturnErrorForAmbiguousRecipientAndNotSendAnything() {
            when(recipientResolver.resolve("Ania")).thenReturn(RecipientResolution.ambiguous());

            String result = tool.sendDiscordDirectMessage("Ania", "Hej", toolContext);

            assertThat(result).startsWith("ERROR").contains("niejednoznaczna");
            verifyNoInteractions(sender);
        }

        @Test
        void shouldSendMessageToResolvedDiscordUser() {
            when(recipientResolver.resolve("Ania")).thenReturn(RecipientResolution.found("999"));

            String result = tool.sendDiscordDirectMessage("Ania", "Obiad gotowy", toolContext);

            assertThat(result).doesNotStartWith("ERROR").contains("Ania");
            verify(sender).sendDirectMessage("999", "Obiad gotowy");
        }

        @Test
        void shouldWorkWithoutToolContext() {
            when(recipientResolver.resolve("Ania")).thenReturn(RecipientResolution.found("999"));

            String result = tool.sendDiscordDirectMessage("Ania", "Hej", null);

            assertThat(result).doesNotStartWith("ERROR");
            verify(sender).sendDirectMessage("999", "Hej");
        }

        @Test
        void shouldReturnGenericErrorWithoutLeakingExceptionDetails() {
            when(recipientResolver.resolve("Ania")).thenReturn(RecipientResolution.found("999"));
            doThrow(new IllegalStateException("tajny-szczegol-discorda")).when(sender).sendDirectMessage("999", "Hej");

            String result = tool.sendDiscordDirectMessage("Ania", "Hej", toolContext);

            assertThat(result).startsWith("ERROR").doesNotContain("tajny-szczegol-discorda");
        }
    }

    @Nested
    class SendChannelMessage {

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        void shouldRejectBlankMessage(String message) {
            String result = tool.sendDiscordChannelMessage("domowy", message, toolContext);

            assertThat(result).startsWith("ERROR");
            verifyNoInteractions(sender);
        }

        @Test
        void shouldReturnErrorForUnknownChannel() {
            String result = tool.sendDiscordChannelMessage("nieistniejacy", "Hej", toolContext);

            assertThat(result).startsWith("ERROR").contains("nieistniejacy").contains("listDiscordTargets");
            verifyNoInteractions(sender);
        }

        @Test
        void shouldReturnErrorForNullChannelName() {
            String result = tool.sendDiscordChannelMessage(null, "Hej", toolContext);

            assertThat(result).startsWith("ERROR");
            verifyNoInteractions(sender);
        }

        @ParameterizedTest
        @ValueSource(strings = {"domowy", "Domowy", "  #DOMOWY  ", "#domowy"})
        void shouldNormalizeChannelNameAndSendToConfiguredChannelId(String channelName) {
            String result = tool.sendDiscordChannelMessage(channelName, "Hej", toolContext);

            assertThat(result).doesNotStartWith("ERROR").contains("#domowy");
            verify(sender).sendChannelMessage("111", "Hej");
        }

        @Test
        void shouldReturnGenericErrorWithoutLeakingExceptionDetails() {
            doThrow(new IllegalStateException("tajny-szczegol-discorda")).when(sender).sendChannelMessage(anyString(), anyString());

            String result = tool.sendDiscordChannelMessage("zakupy", "Mleko", toolContext);

            assertThat(result).startsWith("ERROR").doesNotContain("tajny-szczegol-discorda");
            verify(sender).sendChannelMessage("222", "Mleko");
        }
    }
}

