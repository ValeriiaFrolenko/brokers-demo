package vfrolenko.stand.common.config;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record LoadSettings(
        @NotNull @Positive Integer count,
        @NotNull @PositiveOrZero Integer payloadSize,
        @NotNull @PositiveOrZero Integer rate) {
}
