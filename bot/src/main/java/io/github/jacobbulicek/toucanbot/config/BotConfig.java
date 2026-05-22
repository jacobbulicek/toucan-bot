package io.github.jacobbulicek.toucanbot.config;

import io.github.cdimascio.dotenv.Dotenv;

import java.util.Optional;

public record BotConfig(
        String token,
        Optional<String> devGuildId,
        Optional<String> joinLogChannelId
) {

    public static BotConfig fromEnvironment() {
        Dotenv dotenv = Dotenv.configure()
                .ignoreIfMissing()
                .ignoreIfMalformed()
                .load();

        String token = read(dotenv, "DISCORD_BOT_TOKEN");
        if (token == null || token.isBlank()) {
            throw new IllegalStateException("DISCORD_BOT_TOKEN is not set");
        }

        Optional<String> devGuildId = optional(read(dotenv, "DEV_GUILD_ID"));
        Optional<String> joinLog = optional(read(dotenv, "JOIN_LOG_CHANNEL_ID"));

        return new BotConfig(token, devGuildId, joinLog);
    }

    private static String read(Dotenv dotenv, String key) {
        String fromEnv = System.getenv(key);
        if (fromEnv != null && !fromEnv.isBlank()) {
            return fromEnv;
        }
        return dotenv.get(key);
    }

    private static Optional<String> optional(String value) {
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(value);
    }
}
