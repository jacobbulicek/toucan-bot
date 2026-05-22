package io.github.jacobbulicek.toucanbot.listeners;

import io.github.jacobbulicek.toucanbot.commands.CommandRegistry;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SlashCommandListener extends ListenerAdapter {

    private static final Logger log = LoggerFactory.getLogger(SlashCommandListener.class);

    private final CommandRegistry registry;

    public SlashCommandListener(CommandRegistry registry) {
        this.registry = registry;
    }

    @Override
    public void onSlashCommandInteraction(SlashCommandInteractionEvent event) {
        registry.get(event.getName()).ifPresentOrElse(
                command -> {
                    try {
                        command.handle(event);
                    } catch (RuntimeException e) {
                        log.error("Command '/{}' threw: {}", event.getName(), e.getMessage(), e);
                        if (!event.isAcknowledged()) {
                            event.reply("Something went wrong handling that command.")
                                    .setEphemeral(true)
                                    .queue();
                        }
                    }
                },
                () -> {
                    log.warn("Received unknown slash command '/{}'", event.getName());
                    event.reply("Unknown command.").setEphemeral(true).queue();
                }
        );
    }
}
