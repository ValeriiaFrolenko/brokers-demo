package vfrolenko.stand.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Typed view of stand.yml. There are no defaults in code: a missing key stops the application at startup.
 */
@ConfigurationProperties(prefix = "stand")
public record StandProperties(LoadSettings load, RabbitmqSettings rabbitmq) {

    public StandProperties {
        load = Required.value(load, "stand.load");
        rabbitmq = Required.value(rabbitmq, "stand.rabbitmq");
    }
}
