package io.github.jacobbulicek.toucanbot;

import io.github.jacobbulicek.toucanbot.commands.CommandRegistry;
import io.github.jacobbulicek.toucanbot.config.BotConfig;
import io.github.jacobbulicek.toucanbot.listeners.MemberJoinListener;
import io.github.jacobbulicek.toucanbot.listeners.SlashCommandListener;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.requests.GatewayIntent;
import net.dv8tion.jda.api.utils.MemberCachePolicy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ToucanBot {

    private static final Logger log = LoggerFactory.getLogger(ToucanBot.class);

    private ToucanBot() {
    }

    public static void main(String[] args) {
        BotConfig config;
        try {
            config = BotConfig.fromEnvironment();
        } catch (IllegalStateException e) {
            log.error("Configuration error: {}", e.getMessage());
            log.error("Set DISCORD_BOT_TOKEN in your environment or a .env file. See .env.example for the full template.");
            System.exit(1);
            return;
        }

        CommandRegistry registry = new CommandRegistry();

        JDA jda;
        try {
            jda = JDABuilder.createDefault(config.token())
                    .enableIntents(
                            GatewayIntent.GUILD_MEMBERS,
                            GatewayIntent.GUILD_MESSAGES,
                            GatewayIntent.MESSAGE_CONTENT
                    )
                    .setMemberCachePolicy(MemberCachePolicy.ALL)
                    .addEventListeners(
                            new SlashCommandListener(registry),
                            new MemberJoinListener(config.joinLogChannelId().orElse(null))
                    )
                    .build();
        } catch (RuntimeException e) {
            log.error("Failed to start JDA: {}", e.getMessage());
            System.exit(2);
            return;
        }

        try {
            jda.awaitReady();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Interrupted while waiting for JDA to be ready");
            return;
        }

        config.devGuildId().ifPresentOrElse(
                guildId -> registry.registerGuild(jda, guildId),
                () -> registry.registerGlobal(jda)
        );

        log.info("Toucan Bot is online as {}", jda.getSelfUser().getName());
    }
}
