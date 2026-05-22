package io.github.jacobbulicek.toucanbot.backend.model;

import java.time.Instant;

public record WarningResponse(
        Long id,
        String discordUserId,
        String reason,
        String moderatorId,
        Instant createdAt
) {
    public static WarningResponse from(Warning warning) {
        return new WarningResponse(
                warning.getId(),
                warning.getDiscordUserId(),
                warning.getReason(),
                warning.getModeratorId(),
                warning.getCreatedAt()
        );
    }
}
