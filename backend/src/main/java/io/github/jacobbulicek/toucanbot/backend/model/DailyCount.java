package io.github.jacobbulicek.toucanbot.backend.model;

import java.time.LocalDate;

public record DailyCount(
        LocalDate date,
        long count
) {
}
