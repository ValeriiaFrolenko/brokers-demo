package vfrolenko.stand.rabbit.producer.confirm;

import com.rabbitmq.client.Channel;

import java.io.IOException;
import java.util.concurrent.TimeoutException;

final class BatchConfirms implements ConfirmStrategy {

    private final Channel channel;
    private final int batchSize;
    private int unconfirmed;

    BatchConfirms(Channel channel, int batchSize) {
        this.channel = channel;
        this.batchSize = batchSize;
    }

    @Override
    public void afterPublish() throws IOException, InterruptedException, TimeoutException {
        unconfirmed++;
        if (unconfirmed >= batchSize) {
            waitForBatch();
        }
    }

    @Override
    public void flush() throws IOException, InterruptedException, TimeoutException {
        if (unconfirmed > 0) {
            waitForBatch();
        }
    }

    private void waitForBatch() throws IOException, InterruptedException, TimeoutException {
        channel.waitForConfirmsOrDie(TIMEOUT_MS);
        unconfirmed = 0;
    }
}
