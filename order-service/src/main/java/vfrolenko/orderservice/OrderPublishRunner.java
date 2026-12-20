package vfrolenko.orderservice;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import vfrolenko.stand.common.OrderCreatedEvent;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Component
public class OrderPublishRunner implements ApplicationRunner {

    private final OrderEventPublisher publisher;

    public OrderPublishRunner(OrderEventPublisher publisher) {
        this.publisher = publisher;
    }

    @Override
    public void run(ApplicationArguments args) {
        publisher.publish(new OrderCreatedEvent(
                UUID.randomUUID(),
                "customer-1",
                "product-1",
                1,
                new BigDecimal("9.99"),
                Instant.now()
        ));
        publisher.flush();
    }
}
