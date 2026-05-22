package io.github.jacobbulicek.toucanbot.backend.model;

public record StatsResponse(
        long warningsToday,
        long kicksToday,
        long joinsToday
) {
}
