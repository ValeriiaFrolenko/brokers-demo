package vfrolenko.notificationservice;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.DeliverCallback;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import vfrolenko.stand.common.OrderCreatedEvent;
import vfrolenko.stand.common.StandProperties;
import vfrolenko.stand.common.StandProperties.ConsumerSettings;

import java.io.IOException;
import java.io.UncheckedIOException;

@Component
public class OrderCreatedListener implements SmartLifecycle {

    private static final Logger log = LoggerFactory.getLogger(OrderCreatedListener.class);

    private final Channel channel;
    private final JsonMapper jsonMapper;
    private final String queue;
    private final ConsumerSettings consumer;

    // deliveries of one channel are dispatched one at a time, so these fields need no extra synchronization
    private int unacknowledged;
    private long lastDeliveryTag;

    // basic run metrics, same single-dispatch thread; intentionally minimal (no percentiles) for the stand
    private long received;
    private long totalLatencyMs;
    private long minLatencyMs = Long.MAX_VALUE;
    private long maxLatencyMs = Long.MIN_VALUE;

    private volatile String consumerTag;
    private volatile boolean running;

    public OrderCreatedListener(Channel channel, JsonMapper jsonMapper, StandProperties standProperties) {
        this.channel = channel;
        this.jsonMapper = jsonMapper;
        this.queue = standProperties.rabbitmq().queue().name();
        this.consumer = standProperties.rabbitmq().consumer();
    }

    @Override
    public void start() {
        boolean autoAck = consumer.autoAck();
        try {
            if (!autoAck) {
                channel.basicQos(consumer.prefetch().count(), consumer.prefetch().global());
            }
            consumerTag = channel.basicConsume(queue, autoAck, consumer.tag(), onDeliver(autoAck), tag -> {
            });
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        running = true;
    }

    @Override
    public void stop() {
        if (!running) {
            return;
        }
        running = false;
        try {
            channel.basicCancel(consumerTag);
        } catch (IOException e) {
            log.warn("Failed to cancel consumer {}", consumerTag, e);
        }
        printMetrics();
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    private DeliverCallback onDeliver(boolean autoAck) {
        return (consumerTag, delivery) -> {
            long receiveTimeMs = System.currentTimeMillis();
            long deliveryTag = delivery.getEnvelope().getDeliveryTag();
            try {
                OrderCreatedEvent event = jsonMapper.readValue(delivery.getBody(), OrderCreatedEvent.class);
                onOrderCreated(event, receiveTimeMs);
            } catch (Exception e) {
                log.error("Failed to process delivery {}", deliveryTag, e);
                if (!autoAck) {
                    channel.basicNack(deliveryTag, false, consumer.nackRequeue());
                }
                return;
            }
            if (!autoAck) {
                acknowledge(deliveryTag);
            }
        };
    }

    private void acknowledge(long deliveryTag) throws IOException {
        unacknowledged++;
        lastDeliveryTag = deliveryTag;
        if (unacknowledged >= consumer.ack().batchSize()) {
            channel.basicAck(lastDeliveryTag, consumer.ack().multiple());
            unacknowledged = 0;
        }
    }

    private void onOrderCreated(OrderCreatedEvent event, long receiveTimeMs) {
        recordLatency(receiveTimeMs - event.createdAt().toEpochMilli());
        log.info("Order created: id={}, customer={}, product={}, quantity={}, total={}",
                event.orderId(), event.customerId(), event.product(),
                event.quantity(), event.totalPrice());
    }

    /**
     * Wall-clock latency: publish-time clock and consume-time clock may differ across hosts,
     * so negative values can appear and are kept visible rather than hidden.
     */
    private void recordLatency(long latencyMs) {
        received++;
        totalLatencyMs += latencyMs;
        minLatencyMs = Math.min(minLatencyMs, latencyMs);
        maxLatencyMs = Math.max(maxLatencyMs, latencyMs);
    }

    private void printMetrics() {
        if (received == 0) {
            System.out.println("Consumed 0 messages");
            return;
        }
        System.out.printf("Consumed %d messages, latency ms: avg=%.1f min=%d max=%d%n",
                received, (double) totalLatencyMs / received, minLatencyMs, maxLatencyMs);
    }
}
