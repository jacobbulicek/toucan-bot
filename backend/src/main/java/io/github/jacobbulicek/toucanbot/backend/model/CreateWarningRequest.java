package io.github.jacobbulicek.toucanbot.backend.model;

import jakarta.validation.constraints.NotBlank;

public record CreateWarningRequest(
        @NotBlank String reason,
        @NotBlank String moderatorId
) {
}
