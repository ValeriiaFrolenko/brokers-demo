package vfrolenko.notificationservice;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.DeliverCallback;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.util.concurrent.CountDownLatch;

@Component
public class OrderCreatedListener implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(OrderCreatedListener.class);

    private final Channel channel;
    private final JsonMapper jsonMapper;

    public OrderCreatedListener(Channel channel, JsonMapper jsonMapper) {
        this.channel = channel;
        this.jsonMapper = jsonMapper;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        DeliverCallback onDeliver = (consumerTag, delivery) -> {
            long deliveryTag = delivery.getEnvelope().getDeliveryTag();
            try {
                OrderCreatedEvent event = jsonMapper.readValue(delivery.getBody(), OrderCreatedEvent.class);
                onOrderCreated(event);
                channel.basicAck(deliveryTag, false);
            } catch (Exception e) {
                log.error("Failed to process delivery {}", deliveryTag, e);
                channel.basicNack(deliveryTag, false, false);
            }
        };

        channel.basicConsume(RabbitConfig.QUEUE, false, onDeliver, consumerTag -> {
        });

        new CountDownLatch(1).await();
    }

    private void onOrderCreated(OrderCreatedEvent event) {
        log.info("Order created: id={}, customer={}, product={}, quantity={}, total={}",
                event.orderId(), event.customerId(), event.product(),
                event.quantity(), event.totalPrice());
    }
}
