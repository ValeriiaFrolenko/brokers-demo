package vfrolenko.stand.common.config;

public record QueueSettings(QueueType type, Boolean singleActiveConsumer) {

    public QueueSettings {
        type = Required.value(type, "stand.rabbitmq.queue.type");
        singleActiveConsumer = Required.value(singleActiveConsumer, "stand.rabbitmq.queue.single-active-consumer");
    }
}
