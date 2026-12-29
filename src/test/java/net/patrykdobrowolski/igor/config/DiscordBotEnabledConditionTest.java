package net.patrykdobrowolski.igor.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DiscordBotEnabledConditionTest {

    private final DiscordBotEnabledCondition condition = new DiscordBotEnabledCondition();

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "twoj_token_bota_discord", "  twoj_token_bota_discord  "})
    void shouldRejectMissingBlankOrPlaceholderToken(String token) {
        assertThat(DiscordBotEnabledCondition.isUsableToken(token)).isFalse();
    }

    @Test
    void shouldAcceptRealLookingToken() {
        assertThat(DiscordBotEnabledCondition.isUsableToken("MTIzNDU2.abcdef.secret")).isTrue();
    }

    @Test
    void shouldMatchWhenTokenIsConfiguredInEnvironment() {
        assertThat(condition.matches(contextWith(new MockEnvironment().withProperty("discord.bot-token", "real-token")),
                mock(AnnotatedTypeMetadata.class))).isTrue();
    }

    @Test
    void shouldNotMatchWhenTokenIsPlaceholderInEnvironment() {
        assertThat(condition.matches(contextWith(new MockEnvironment().withProperty("discord.bot-token", "twoj_token_bota_discord")),
                mock(AnnotatedTypeMetadata.class))).isFalse();
    }

    @Test
    void shouldNotMatchWhenTokenIsMissingInEnvironment() {
        assertThat(condition.matches(contextWith(new MockEnvironment()), mock(AnnotatedTypeMetadata.class))).isFalse();
    }

    private static ConditionContext contextWith(MockEnvironment environment) {
        ConditionContext context = mock(ConditionContext.class);
        when(context.getEnvironment()).thenReturn(environment);
        return context;
    }
}
