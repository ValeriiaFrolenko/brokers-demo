package vfrolenko.stand.rabbit.common.config;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AckSettings(@NotNull @Positive Integer batchSize) {
}
