package vfrolenko.stand.rabbit.config.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record PublisherSettings(
        @NotNull Boolean persistent,
        @NotNull @Valid ConfirmSettings confirms) {
}
