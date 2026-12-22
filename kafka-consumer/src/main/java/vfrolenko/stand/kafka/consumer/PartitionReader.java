package vfrolenko.stand.kafka.consumer;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRebalanceListener;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import vfrolenko.stand.kafka.common.KafkaStandTopology;
import vfrolenko.stand.kafka.common.config.KafkaSettings;

import java.time.Duration;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * One member of the consumer group. KafkaConsumer is not thread-safe: run() owns it from start to close.
 */
final class PartitionReader implements Runnable, ConsumerRebalanceListener {

    private static final Logger log = LoggerFactory.getLogger(PartitionReader.class);
    private static final Duration POLL_TIMEOUT = Duration.ofMillis(100);

    private final KafkaConsumer<byte[], byte[]> consumer;
    private final int commitBatchSize;
    private final Consumer<byte[]> handler;
    private final BooleanSupplier running;
    private final Map<TopicPartition, OffsetAndMetadata> uncommitted = new HashMap<>();
    private int uncommittedCount;

    PartitionReader(KafkaSettings settings, Consumer<byte[]> handler, BooleanSupplier running) {
        this.commitBatchSize = settings.consumer().commitBatchSize();
        this.handler = handler;
        this.running = running;
        this.consumer = new KafkaConsumer<>(Map.<String, Object>of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, settings.bootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG, KafkaStandTopology.GROUP,
                ConsumerConfig.GROUP_PROTOCOL_CONFIG, "consumer",
                ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false,
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                ConsumerConfig.FETCH_MIN_BYTES_CONFIG, settings.consumer().fetchMinBytes(),
                ConsumerConfig.FETCH_MAX_WAIT_MS_CONFIG, settings.consumer().fetchMaxWaitMs()),
                new ByteArrayDeserializer(), new ByteArrayDeserializer());
    }

    @Override
    public void run() {
        try (consumer) {
            consumer.subscribe(List.of(KafkaStandTopology.TOPIC), this);
            while (running.getAsBoolean()) {
                for (ConsumerRecord<byte[], byte[]> record : consumer.poll(POLL_TIMEOUT)) {
                    handler.accept(record.value());
                    markProcessed(record);
                }
            }
            commitAndWait();
        }
    }

    @Override
    public void onPartitionsRevoked(Collection<TopicPartition> partitions) {
        commitAndWait();
    }

    @Override
    public void onPartitionsAssigned(Collection<TopicPartition> partitions) {
    }

    private void markProcessed(ConsumerRecord<byte[], byte[]> record) {
        uncommitted.put(new TopicPartition(record.topic(), record.partition()),
                new OffsetAndMetadata(record.offset() + 1));
        uncommittedCount++;
        if (uncommittedCount >= commitBatchSize) {
            commitWithoutWaiting();
        }
    }

    private void commitWithoutWaiting() {
        consumer.commitAsync(new HashMap<>(uncommitted), (offsets, e) -> {
            if (e != null) {
                log.warn("Failed to commit offsets {}", offsets, e);
            }
        });
        reset();
    }

    private void commitAndWait() {
        if (uncommittedCount > 0) {
            consumer.commitSync(uncommitted);
            reset();
        }
    }

    private void reset() {
        uncommitted.clear();
        uncommittedCount = 0;
    }
}
