package vfrolenko.stand.rabbit.common.config;

import jakarta.validation.constraints.NotNull;

public record QueueSettings(
        @NotNull QueueType type,
        @NotNull Boolean singleActiveConsumer) {
}
