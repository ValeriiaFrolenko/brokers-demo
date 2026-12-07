package vfrolenko.orderservice;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    public record CreateOrderRequest(String customerId, String product,
                                     int quantity, BigDecimal totalPrice) {
    }

    public record CreateOrderResponse(UUID orderId) {
    }

    private final OrderEventPublisher publisher;

    public OrderController(OrderEventPublisher publisher) {
        this.publisher = publisher;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreateOrderResponse create(@RequestBody CreateOrderRequest request) {
        var event = new OrderCreatedEvent(
                UUID.randomUUID(),
                request.customerId(),
                request.product(),
                request.quantity(),
                request.totalPrice(),
                Instant.now()
        );

        publisher.publish(event);

        return new CreateOrderResponse(event.orderId());
    }
}