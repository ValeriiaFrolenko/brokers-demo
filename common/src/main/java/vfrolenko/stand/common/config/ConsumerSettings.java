package vfrolenko.stand.common.config;

public record ConsumerSettings(Boolean autoAck, PrefetchSettings prefetch, AckSettings ack) {

    public ConsumerSettings {
        autoAck = Required.value(autoAck, "stand.rabbitmq.consumer.auto-ack");
        prefetch = Required.value(prefetch, "stand.rabbitmq.consumer.prefetch");
        ack = Required.value(ack, "stand.rabbitmq.consumer.ack");
        if (!autoAck && prefetch.count() > 0 && ack.batchSize() > prefetch.count()) {
            throw new IllegalArgumentException(
                    "stand.rabbitmq.consumer: ack.batch-size must not exceed a non-zero prefetch.count");
        }
    }
}
