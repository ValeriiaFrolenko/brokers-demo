package vfrolenko.stand.common.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Typed view of stand.yml. There are no defaults in code: a missing key stops the application at startup.
 */
@Validated
@ConfigurationProperties(prefix = "stand")
public record StandProperties(
        @NotNull @Valid LoadSettings load,
        @NotNull @Valid RabbitmqSettings rabbitmq) {
}
