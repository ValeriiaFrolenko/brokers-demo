package vfrolenko.stand.kafka.common.config;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record ConsumerSettings(
        @NotNull @Positive Integer count,
        @NotNull @Positive Integer commitBatchSize,
        @NotNull @PositiveOrZero Integer fetchMinBytes,
        @NotNull @PositiveOrZero Integer fetchMaxWaitMs) {
}
