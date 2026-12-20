package vfrolenko.orderservice;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import vfrolenko.stand.common.OrderCreatedEvent;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Publishes {@code --count} messages at {@code --rate} msg/s with a {@code --payload-size}-character filler.
 * With no arguments the behaviour is unchanged: one message, then exit.
 *
 * Verified against RabbitMQ 4.4 documentation (docs/limits.md): the broker rejects messages larger than
 * {@code max_message_size}, default 16 MiB (configurable up to 512 MiB). Payloads of tens of KB used here
 * are far below that limit. The connection-level frame_max (default 128 KiB, docs/networking.md) is a per-frame
 * transport setting negotiated at connection tuning, not a documented message size cap.
 */
@Component
public class OrderPublishRunner implements ApplicationRunner {

    private final OrderEventPublisher publisher;
    private final JsonMapper jsonMapper;

    public OrderPublishRunner(OrderEventPublisher publisher, JsonMapper jsonMapper) {
        this.publisher = publisher;
        this.jsonMapper = jsonMapper;
    }

    @Override
    public void run(ApplicationArguments args) {
        int count = intOption(args, "count", 1);
        int rate = intOption(args, "rate", 0);
        int payloadSize = intOption(args, "payload-size", 100);
        if (count < 1) {
            throw new IllegalArgumentException("--count must be at least 1");
        }
        if (rate < 0) {
            throw new IllegalArgumentException("--rate must not be negative (0 = unlimited)");
        }
        if (payloadSize < 0) {
            throw new IllegalArgumentException("--payload-size must not be negative");
        }

        String payload = "x".repeat(payloadSize);
        // measure the serialized size once; all messages have the same shape (UUID and Instant encode to fixed lengths)
        int bodyBytes = jsonMapper.writeValueAsBytes(sampleEvent(payload)).length;

        long startNanos = System.nanoTime();
        for (int i = 0; i < count; i++) {
            publisher.publish(new OrderCreatedEvent(
                    UUID.randomUUID(),
                    "customer-1",
                    "product-1",
                    1,
                    new BigDecimal("9.99"),
                    Instant.now(),
                    payload
            ));
            if (rate > 0 && i < count - 1) {
                sleepBetweenMessages(rate, startNanos, i + 1);
            }
        }
        publisher.flush();
        double durationSeconds = (System.nanoTime() - startNanos) / 1_000_000_000.0;
        System.out.printf("Published %d messages in %.3fs (%.1f msg/s), ~%d bytes per message%n",
                count, durationSeconds, count / durationSeconds, bodyBytes);
    }

    private static OrderCreatedEvent sampleEvent(String payload) {
        return new OrderCreatedEvent(UUID.randomUUID(), "customer-1", "product-1",
                1, new BigDecimal("9.99"), Instant.now(), payload);
    }

    /**
     * Pace to an absolute schedule so slow publishes do not accumulate drift.
     */
    private static void sleepBetweenMessages(int rate, long startNanos, int published) {
        long dueNanos = startNanos + (long) (published * 1_000_000_000.0 / rate);
        long remainingNanos = dueNanos - System.nanoTime();
        if (remainingNanos > 0) {
            try {
                TimeUnit.NANOSECONDS.sleep(remainingNanos);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted while pacing publication", e);
            }
        }
    }

    private static int intOption(ApplicationArguments args, String name, int defaultValue) {
        if (!args.containsOption(name)) {
            return defaultValue;
        }
        String value = args.getOptionValues(name).getFirst();
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("--" + name + " expects an integer, got: " + value);
        }
    }
}
