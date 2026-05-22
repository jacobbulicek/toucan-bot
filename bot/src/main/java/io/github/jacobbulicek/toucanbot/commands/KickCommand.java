package io.github.jacobbulicek.toucanbot.commands;

import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.InteractionContextType;
import net.dv8tion.jda.api.interactions.commands.DefaultMemberPermissions;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class KickCommand implements SlashCommand {

    private static final Logger log = LoggerFactory.getLogger(KickCommand.class);

    @Override
    public String name() {
        return "kick";
    }

    @Override
    public SlashCommandData data() {
        return Commands.slash(name(), "Kick a member from this server.")
                .addOptions(
                        new OptionData(OptionType.USER, "user", "The member to kick", true),
                        new OptionData(OptionType.STRING, "reason", "Audit log reason", false)
                )
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(Permission.KICK_MEMBERS))
                .setContexts(InteractionContextType.GUILD);
    }

    @Override
    public void handle(SlashCommandInteractionEvent event) {
        if (event.getGuild() == null || event.getMember() == null) {
            event.reply("This command can only be used inside a server.").setEphemeral(true).queue();
            return;
        }

        Member invoker = event.getMember();
        if (!invoker.hasPermission(Permission.KICK_MEMBERS)) {
            event.reply("You need the KICK_MEMBERS permission to use this.").setEphemeral(true).queue();
            return;
        }

        Member self = event.getGuild().getSelfMember();
        if (!self.hasPermission(Permission.KICK_MEMBERS)) {
            event.reply("I am missing the KICK_MEMBERS permission in this server.").setEphemeral(true).queue();
            return;
        }

        OptionMapping userOption = event.getOption("user");
        if (userOption == null) {
            event.reply("Missing required 'user' option.").setEphemeral(true).queue();
            return;
        }
        User target = userOption.getAsUser();
        Member targetMember = event.getGuild().getMember(target);
        if (targetMember == null) {
            event.reply("That user does not appear to be in this server.").setEphemeral(true).queue();
            return;
        }

        if (!self.canInteract(targetMember)) {
            event.reply("I cannot kick that member; their role is higher than mine.").setEphemeral(true).queue();
            return;
        }
        if (!invoker.canInteract(targetMember)) {
            event.reply("You cannot kick a member whose role is at or above yours.").setEphemeral(true).queue();
            return;
        }

        String reason = event.getOption("reason", "No reason provided", OptionMapping::getAsString);

        // Discord interaction tokens expire after 3 seconds; defer so the kick REST call has time to complete.
        event.deferReply().queue();
        targetMember.kick().reason(reason).queue(
                ok -> {
                    log.info("{} kicked {} from '{}' (reason: {})",
                            invoker.getUser().getName(),
                            target.getName(),
                            event.getGuild().getName(),
                            reason);
                    event.getHook()
                            .sendMessage("Kicked " + target.getAsMention() + ". Reason: " + reason)
                            .queue();
                },
                err -> {
                    log.warn("Kick failed for {}: {}", target.getName(), err.getMessage());
                    event.getHook()
                            .sendMessage("Failed to kick that member: " + err.getMessage())
                            .queue();
                }
        );
    }
}
