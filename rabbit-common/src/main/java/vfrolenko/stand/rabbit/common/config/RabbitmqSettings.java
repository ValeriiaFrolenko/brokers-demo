package vfrolenko.stand.rabbit.common.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record RabbitmqSettings(
        @NotNull @Valid ConnectionSettings connection,
        @NotNull @Valid QueueSettings queue,
        @NotNull @Valid PublisherSettings publisher,
        @NotNull @Valid ConsumerSettings consumer) {
}
