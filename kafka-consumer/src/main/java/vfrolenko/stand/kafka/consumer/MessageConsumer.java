package vfrolenko.stand.kafka.consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import vfrolenko.stand.common.BenchmarkMessage;
import vfrolenko.stand.common.stats.LatencyStats;
import vfrolenko.stand.kafka.common.config.KafkaStandProperties;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Runs stand.kafka.consumer.count readers, one thread each.
 */
@Component
public class MessageConsumer implements SmartLifecycle {

    private static final Logger log = LoggerFactory.getLogger(MessageConsumer.class);

    private final JsonMapper jsonMapper;
    private final KafkaStandProperties properties;
    private final TopicCleaner topicCleaner;
    private final LatencyStats latency = new LatencyStats();
    private final AtomicInteger remaining;
    private final CompletableFuture<Void> expectedMessages = new CompletableFuture<>();
    private final List<Thread> threads = new ArrayList<>();

    private volatile boolean running;

    public MessageConsumer(JsonMapper jsonMapper, KafkaStandProperties properties, TopicCleaner topicCleaner) {
        this.jsonMapper = jsonMapper;
        this.properties = properties;
        this.topicCleaner = topicCleaner;
        this.remaining = new AtomicInteger(properties.load().count());
    }

    @Override
    public void start() {
        topicCleaner.deleteExistingRecords();
        running = true;
        for (int i = 0; i < properties.kafka().consumer().count(); i++) {
            PartitionReader reader = new PartitionReader(properties.kafka(), this::handle, () -> running);
            Thread thread = new Thread(reader, "kafka-reader-" + i);
            thread.setDaemon(true);
            thread.setUncaughtExceptionHandler((failed, e) -> expectedMessages.completeExceptionally(e));
            threads.add(thread);
            thread.start();
        }
    }

    /**
     * Blocks until stand.load.count messages have been handled or a reader has failed.
     */
    void awaitExpectedMessages() {
        expectedMessages.join();
    }

    @Override
    public void stop() {
        running = false;
        try {
            for (Thread thread : threads) {
                thread.join();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        System.out.println(latency.summary());
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    private void handle(byte[] body) {
        long receiveTimeMs = System.currentTimeMillis();
        try {
            BenchmarkMessage message = jsonMapper.readValue(body, BenchmarkMessage.class);
            latency.record(receiveTimeMs - message.createdAt().toEpochMilli());
            log.debug("Received message {}", message.id());
        } catch (Exception e) {
            log.error("Failed to process a record", e);
        }
        if (remaining.decrementAndGet() == 0) {
            expectedMessages.complete(null);
        }
    }
}
