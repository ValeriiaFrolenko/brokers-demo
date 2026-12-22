package vfrolenko.stand.common.config;

public record RabbitmqSettings(
        ConnectionSettings connection,
        QueueSettings queue,
        PublisherSettings publisher,
        ConsumerSettings consumer) {

    public RabbitmqSettings {
        connection = Required.value(connection, "stand.rabbitmq.connection");
        queue = Required.value(queue, "stand.rabbitmq.queue");
        publisher = Required.value(publisher, "stand.rabbitmq.publisher");
        consumer = Required.value(consumer, "stand.rabbitmq.consumer");
    }
}
