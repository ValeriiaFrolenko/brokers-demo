package vfrolenko.stand.rabbit.producer.confirm;

import com.rabbitmq.client.Channel;
import vfrolenko.stand.rabbit.config.config.ConfirmSettings;

import java.io.IOException;

public final class ConfirmStrategies {

    private ConfirmStrategies() {
    }

    public static ConfirmStrategy create(Channel channel, ConfirmSettings settings) throws IOException {
        if (!settings.enabled()) {
            return new ConfirmStrategy() {
            };
        }
        channel.confirmSelect();
        return switch (settings.mode()) {
            case PER_MESSAGE -> new PerMessageConfirms(channel);
            case BATCH -> new BatchConfirms(channel, settings.batchSize());
            case ASYNC -> new AsyncConfirms(channel, settings.maxInFlight());
        };
    }
}
