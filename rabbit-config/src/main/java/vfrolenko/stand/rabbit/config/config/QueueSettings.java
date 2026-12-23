package vfrolenko.stand.rabbit.config.config;

import jakarta.validation.constraints.NotNull;

public record QueueSettings(
        @NotNull QueueType type,
        @NotNull Boolean singleActiveConsumer) {
}
