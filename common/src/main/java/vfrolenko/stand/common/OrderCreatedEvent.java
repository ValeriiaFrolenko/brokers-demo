package vfrolenko.stand.common;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record OrderCreatedEvent(
        UUID orderId,
        String customerId,
        String product,
        int quantity,
        BigDecimal totalPrice,
        Instant createdAt,
        String payload
) {
}