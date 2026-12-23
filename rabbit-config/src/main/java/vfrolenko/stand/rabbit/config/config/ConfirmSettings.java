package vfrolenko.stand.rabbit.config.config;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ConfirmSettings(
        @NotNull Boolean enabled,
        @NotNull ConfirmMode mode,
        @NotNull @Positive Integer batchSize,
        @NotNull @Positive Integer maxInFlight) {
}
