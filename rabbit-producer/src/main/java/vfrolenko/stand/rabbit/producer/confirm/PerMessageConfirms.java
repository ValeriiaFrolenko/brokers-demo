package vfrolenko.stand.rabbit.producer.confirm;

import com.rabbitmq.client.Channel;

import java.io.IOException;
import java.util.concurrent.TimeoutException;

final class PerMessageConfirms implements ConfirmStrategy {

    private final Channel channel;

    PerMessageConfirms(Channel channel) {
        this.channel = channel;
    }

    @Override
    public void afterPublish() throws IOException, InterruptedException, TimeoutException {
        channel.waitForConfirmsOrDie(TIMEOUT_MS);
    }
}
