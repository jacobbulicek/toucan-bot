package io.github.jacobbulicek.toucanbot.commands;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;

public final class PingCommand implements SlashCommand {

    @Override
    public String name() {
        return "ping";
    }

    @Override
    public SlashCommandData data() {
        return Commands.slash(name(), "Check that the bot is alive and report the gateway latency.");
    }

    @Override
    public void handle(SlashCommandInteractionEvent event) {
        long gatewayPing = event.getJDA().getGatewayPing();
        event.reply("Pong! latency " + gatewayPing + "ms")
                .setEphemeral(true)
                .queue();
    }
}
