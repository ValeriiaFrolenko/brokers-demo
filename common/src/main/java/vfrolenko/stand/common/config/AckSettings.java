package vfrolenko.stand.common.config;

public record AckSettings(Integer batchSize) {

    public AckSettings {
        batchSize = Required.value(batchSize, "stand.rabbitmq.consumer.ack.batch-size");
        if (batchSize < 1) {
            throw new IllegalArgumentException("stand.rabbitmq.consumer.ack.batch-size must be at least 1");
        }
    }
}
