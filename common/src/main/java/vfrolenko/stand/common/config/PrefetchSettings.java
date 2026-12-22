package vfrolenko.stand.common.config;

public record PrefetchSettings(Integer count) {

    public PrefetchSettings {
        count = Required.value(count, "stand.rabbitmq.consumer.prefetch.count");
        if (count < 0 || count > 65535) {
            throw new IllegalArgumentException("stand.rabbitmq.consumer.prefetch.count must be between 0 and 65535");
        }
    }
}
