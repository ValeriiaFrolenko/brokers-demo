package vfrolenko.stand.rabbit.consumer;

import com.rabbitmq.client.Channel;

import java.io.IOException;

/**
 * Sends one ack per batch. Batches above 1 are acknowledged with multiple=true.
 */
final class Acknowledger {

    private final Channel channel;
    private final int batchSize;
    private int pending;
    private long lastDeliveryTag;

    Acknowledger(Channel channel, int batchSize) {
        this.channel = channel;
        this.batchSize = batchSize;
    }

    synchronized void acknowledge(long deliveryTag) throws IOException {
        pending++;
        lastDeliveryTag = deliveryTag;
        if (pending >= batchSize) {
            flush();
        }
    }

    synchronized void flush() throws IOException {
        if (pending > 0) {
            channel.basicAck(lastDeliveryTag, batchSize > 1);
            pending = 0;
        }
    }
}
