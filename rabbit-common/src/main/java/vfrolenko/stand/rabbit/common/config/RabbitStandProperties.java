package vfrolenko.stand.rabbit.common.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import vfrolenko.stand.common.load.LoadSettings;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Typed view of rabbit-stand.yml. There are no defaults in code: a missing key stops the application at startup.
 */
@Validated
@ConfigurationProperties(prefix = "stand")
public record RabbitStandProperties(
        @NotNull @Valid LoadSettings load,
        @NotNull @Valid RabbitmqSettings rabbitmq) {
}
