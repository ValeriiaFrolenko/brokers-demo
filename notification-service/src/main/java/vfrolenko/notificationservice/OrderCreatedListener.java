package vfrolenko.notificationservice;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class OrderCreatedListener {

    private static final Logger log = LoggerFactory.getLogger(OrderCreatedListener.class);

    @RabbitListener(queues = RabbitConfig.QUEUE)
    public void onOrderCreated(OrderCreatedEvent event) {
        log.info("Order created: id={}, customer={}, product={}, quantity={}, total={}",
                event.orderId(), event.customerId(), event.product(),
                event.quantity(), event.totalPrice());
    }
}