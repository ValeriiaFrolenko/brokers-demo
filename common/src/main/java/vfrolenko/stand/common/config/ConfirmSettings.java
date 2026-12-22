package vfrolenko.stand.common.config;

public record ConfirmSettings(Boolean enabled, ConfirmMode mode, Integer batchSize, Integer maxInFlight) {

    public ConfirmSettings {
        enabled = Required.value(enabled, "stand.rabbitmq.publisher.confirms.enabled");
        mode = Required.value(mode, "stand.rabbitmq.publisher.confirms.mode");
        batchSize = Required.value(batchSize, "stand.rabbitmq.publisher.confirms.batch-size");
        maxInFlight = Required.value(maxInFlight, "stand.rabbitmq.publisher.confirms.max-in-flight");
        if (batchSize < 1 || maxInFlight < 1) {
            throw new IllegalArgumentException(
                    "stand.rabbitmq.publisher.confirms: batch-size and max-in-flight must be positive");
        }
    }
}
