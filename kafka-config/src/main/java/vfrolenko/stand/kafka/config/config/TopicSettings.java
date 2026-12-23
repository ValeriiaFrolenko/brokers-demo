package vfrolenko.stand.kafka.config.config;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record TopicSettings(@NotNull @Positive Integer partitions) {
}
