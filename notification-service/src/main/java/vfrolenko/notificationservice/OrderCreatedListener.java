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

    // deliveries of one channel are dispatched one at a time, so these two fields need no extra synchronization
    private int unacknowledged;
    private long lastDeliveryTag;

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
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    private DeliverCallback onDeliver(boolean autoAck) {
        return (consumerTag, delivery) -> {
            long deliveryTag = delivery.getEnvelope().getDeliveryTag();
            try {
                OrderCreatedEvent event = jsonMapper.readValue(delivery.getBody(), OrderCreatedEvent.class);
                onOrderCreated(event);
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

    private void onOrderCreated(OrderCreatedEvent event) {
        log.info("Order created: id={}, customer={}, product={}, quantity={}, total={}",
                event.orderId(), event.customerId(), event.product(),
                event.quantity(), event.totalPrice());
    }
}
