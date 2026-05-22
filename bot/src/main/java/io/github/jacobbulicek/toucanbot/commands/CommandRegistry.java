package io.github.jacobbulicek.toucanbot.commands;

import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class CommandRegistry {

    private static final Logger log = LoggerFactory.getLogger(CommandRegistry.class);

    private final Map<String, SlashCommand> commands = new LinkedHashMap<>();

    public CommandRegistry() {
        register(new PingCommand());
        register(new KickCommand());
    }

    public void register(SlashCommand command) {
        commands.put(command.name(), command);
    }

    public Optional<SlashCommand> get(String name) {
        return Optional.ofNullable(commands.get(name));
    }

    public void registerGuild(JDA jda, String guildId) {
        Guild guild = jda.getGuildById(guildId);
        if (guild == null) {
            log.warn("DEV_GUILD_ID '{}' was not found; falling back to global registration", guildId);
            registerGlobal(jda);
            return;
        }
        guild.updateCommands()
                .addCommands(commandData())
                .queue(
                        ok -> log.info("Registered {} guild-scoped commands in '{}'", commands.size(), guild.getName()),
                        err -> log.error("Failed to register guild commands: {}", err.getMessage())
                );
    }

    public void registerGlobal(JDA jda) {
        jda.updateCommands()
                .addCommands(commandData())
                .queue(
                        ok -> log.info("Registered {} global commands (may take up to an hour to propagate)", commands.size()),
                        err -> log.error("Failed to register global commands: {}", err.getMessage())
                );
    }

    private List<SlashCommandData> commandData() {
        return commands.values().stream().map(SlashCommand::data).toList();
    }
}
