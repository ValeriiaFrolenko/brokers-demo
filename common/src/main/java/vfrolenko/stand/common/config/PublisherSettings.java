package vfrolenko.stand.common.config;

public record PublisherSettings(Boolean persistent, ConfirmSettings confirms) {

    public PublisherSettings {
        persistent = Required.value(persistent, "stand.rabbitmq.publisher.persistent");
        confirms = Required.value(confirms, "stand.rabbitmq.publisher.confirms");
    }
}
