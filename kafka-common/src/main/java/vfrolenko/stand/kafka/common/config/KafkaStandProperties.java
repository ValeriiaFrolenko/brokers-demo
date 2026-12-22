package vfrolenko.stand.kafka.common.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;
import vfrolenko.stand.common.load.LoadSettings;

/**
 * Typed view of kafka-stand.yml. There are no defaults in code: a missing key stops the application at startup.
 */
@Validated
@ConfigurationProperties(prefix = "stand")
public record KafkaStandProperties(
        @NotNull @Valid LoadSettings load,
        @NotNull @Valid KafkaSettings kafka) {
}
