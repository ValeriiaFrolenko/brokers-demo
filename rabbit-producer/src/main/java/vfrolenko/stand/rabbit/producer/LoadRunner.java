package vfrolenko.stand.rabbit.producer;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import vfrolenko.stand.common.BenchmarkMessage;
import vfrolenko.stand.common.load.RateLimiter;
import vfrolenko.stand.common.load.LoadSettings;
import vfrolenko.stand.rabbit.common.config.RabbitStandProperties;

import java.time.Instant;
import java.util.UUID;

@Component
public class LoadRunner implements ApplicationRunner {

    private final ConsumerAwaiter consumerAwaiter;
    private final MessagePublisher publisher;
    private final JsonMapper jsonMapper;
    private final LoadSettings load;

    public LoadRunner(ConsumerAwaiter consumerAwaiter, MessagePublisher publisher, JsonMapper jsonMapper,
                      RabbitStandProperties properties) {
        this.consumerAwaiter = consumerAwaiter;
        this.publisher = publisher;
        this.jsonMapper = jsonMapper;
        this.load = properties.load();
    }

    @Override
    public void run(ApplicationArguments args) {
        consumerAwaiter.awaitConsumer();

        String payload = "x".repeat(load.payloadSize());
        int bodyBytes = jsonMapper.writeValueAsBytes(newMessage(payload)).length;

        long startNanos = System.nanoTime();
        publishAll(payload, new RateLimiter(load.rate(), startNanos));
        double durationSeconds = (System.nanoTime() - startNanos) / 1_000_000_000.0;

        System.out.printf("Published %d messages in %.3fs (%.1f msg/s), ~%d bytes per message%n",
                load.count(), durationSeconds, load.count() / durationSeconds, bodyBytes);
    }

    private void publishAll(String payload, RateLimiter rateLimiter) {
        for (int published = 0; published < load.count(); published++) {
            rateLimiter.awaitTurn(published);
            publisher.publish(newMessage(payload));
        }
        publisher.flush();
    }

    private static BenchmarkMessage newMessage(String payload) {
        return new BenchmarkMessage(UUID.randomUUID(), Instant.now(), payload);
    }
}
