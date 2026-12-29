package net.patrykdobrowolski.igor.adapter.discord;

import lombok.RequiredArgsConstructor;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.concrete.PrivateChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.requests.RestAction;
import net.patrykdobrowolski.igor.config.DiscordBotEnabledCondition;
import net.patrykdobrowolski.igor.port.DiscordMessageSender;
import org.springframework.context.annotation.Conditional;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Service
@Conditional(DiscordBotEnabledCondition.class)
@RequiredArgsConstructor
public class DiscordMessageSenderImpl implements DiscordMessageSender {

    private static final long REQUEST_TIMEOUT_SECONDS = 15;

    private final JDA jda;

    @Override
    public void sendDirectMessage(String discordUserId, String content) {
        List<String> chunks = requireChunks(content);
        ensureConnected();

        User user = await(jda.retrieveUserById(discordUserId));
        PrivateChannel privateChannel = await(user.openPrivateChannel());
        for (String chunk : chunks) {
            await(privateChannel.sendMessage(chunk).setAllowedMentions(DiscordMessageUtils.NO_MENTIONS));
        }
    }

    @Override
    public void sendChannelMessage(String channelId, String content) {
        List<String> chunks = requireChunks(content);
        ensureConnected();

        MessageChannel channel = jda.getChannelById(MessageChannel.class, channelId);
        if (channel == null) {
            throw new IllegalArgumentException("Nie znaleziono kanału tekstowego o ID: " + channelId);
        }
        for (String chunk : chunks) {
            await(channel.sendMessage(chunk).setAllowedMentions(DiscordMessageUtils.NO_MENTIONS));
        }
    }

    private static List<String> requireChunks(String content) {
        List<String> chunks = DiscordMessageUtils.split(content);
        if (chunks.isEmpty()) {
            throw new IllegalArgumentException("Treść wiadomości nie może być pusta");
        }
        return chunks;
    }

    /**
     * Cache JDA jest zapełniany dopiero po zalogowaniu - przed tym kanały nie są dostępne,
     * więc zamiast mylącego "nie znaleziono kanału" zgłaszamy jasny błąd.
     */
    private void ensureConnected() {
        if (jda.getStatus() != JDA.Status.CONNECTED) {
            throw new IllegalStateException("Bot Discord nie jest jeszcze połączony (status: " + jda.getStatus() + ")");
        }
    }

    private static <T> T await(RestAction<T> action) {
        CompletableFuture<T> future = action.submit();
        try {
            return future.get(REQUEST_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            future.cancel(true);
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Przerwano wysyłanie wiadomości na Discordzie", e);
        } catch (TimeoutException e) {
            future.cancel(true);
            throw new IllegalStateException("Przekroczono czas oczekiwania na odpowiedź Discorda (" + REQUEST_TIMEOUT_SECONDS + " s)", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("Discord odrzucił żądanie", e.getCause() != null ? e.getCause() : e);
        }
    }
}
