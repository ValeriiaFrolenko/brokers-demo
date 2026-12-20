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
        // filler to control relative message size ("x".repeat(n)); not part of a real contract
        String payload
) {
}