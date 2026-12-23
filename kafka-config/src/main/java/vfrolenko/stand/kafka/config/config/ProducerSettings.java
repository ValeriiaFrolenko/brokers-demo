package vfrolenko.stand.kafka.config.config;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;

public record ProducerSettings(
        @NotNull @Pattern(regexp = "all|1|0") String acks,
        @NotNull @PositiveOrZero Integer batchSize,
        @NotNull @PositiveOrZero Integer lingerMs) {
}
