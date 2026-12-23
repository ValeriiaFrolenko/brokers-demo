package vfrolenko.stand.kafka.config.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record KafkaSettings(
        @NotBlank String bootstrapServers,
        @NotNull @Valid TopicSettings topic,
        @NotNull @Valid ProducerSettings producer,
        @NotNull @Valid ConsumerSettings consumer) {
}
