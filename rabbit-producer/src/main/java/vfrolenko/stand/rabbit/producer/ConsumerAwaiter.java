package vfrolenko.stand.rabbit.producer;

import com.rabbitmq.client.Channel;
import org.springframework.stereotype.Component;
import vfrolenko.stand.rabbit.common.RabbitStandTopology;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Duration;

/**
 * Blocks until the queue has a consumer, so that consumer startup time does not count as latency.
 */
@Component
public class ConsumerAwaiter {

    private static final Duration TIMEOUT = Duration.ofSeconds(60);
    private static final Duration POLL_INTERVAL = Duration.ofMillis(100);

    private final Channel channel;

    public ConsumerAwaiter(Channel channel) {
        this.channel = channel;
    }

    public void awaitConsumer() {
        long deadlineNanos = System.nanoTime() + TIMEOUT.toNanos();
        try {
            while (channel.consumerCount(RabbitStandTopology.QUEUE) == 0) {
                if (System.nanoTime() > deadlineNanos) {
                    throw new IllegalStateException("No consumer subscribed within " + TIMEOUT.toSeconds() + "s");
                }
                Thread.sleep(POLL_INTERVAL.toMillis());
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for a consumer", e);
        }
    }
}
