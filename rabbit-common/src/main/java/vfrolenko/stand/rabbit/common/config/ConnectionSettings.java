package vfrolenko.stand.rabbit.common.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ConnectionSettings(
        @NotBlank String host,
        @NotNull @Positive Integer port,
        @NotBlank String username,
        @NotBlank String password) {
}
