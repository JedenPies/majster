package net.patrykdobrowolski.igor.port;

public interface DiscordMessageSender {
    void sendDirectMessage(String discordUserId, String content);

    void sendChannelMessage(String channelId, String content);
}
