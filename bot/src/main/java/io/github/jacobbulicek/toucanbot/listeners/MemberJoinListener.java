package io.github.jacobbulicek.toucanbot.listeners;

import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.events.guild.member.GuildMemberJoinEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// Requires the SERVER MEMBERS privileged intent in the developer portal; without it this listener never fires.
public final class MemberJoinListener extends ListenerAdapter {

    private static final Logger log = LoggerFactory.getLogger(MemberJoinListener.class);

    private final String joinLogChannelId;

    // joinLogChannelId == null disables the welcome message; joins are still logged to the console.
    public MemberJoinListener(String joinLogChannelId) {
        this.joinLogChannelId = joinLogChannelId;
    }

    @Override
    public void onGuildMemberJoin(GuildMemberJoinEvent event) {
        log.info("Member joined '{}': {} ({})",
                event.getGuild().getName(),
                event.getUser().getName(),
                event.getUser().getId());

        if (joinLogChannelId == null) {
            return;
        }

        TextChannel channel = event.getGuild().getTextChannelById(joinLogChannelId);
        if (channel == null) {
            log.warn("JOIN_LOG_CHANNEL_ID '{}' not found in guild '{}'", joinLogChannelId, event.getGuild().getName());
            return;
        }
        if (!channel.canTalk()) {
            log.warn("Cannot send join-log message in #{}: missing permission", channel.getName());
            return;
        }
        channel.sendMessage("Welcome " + event.getMember().getAsMention() + "!").queue();
    }
}
