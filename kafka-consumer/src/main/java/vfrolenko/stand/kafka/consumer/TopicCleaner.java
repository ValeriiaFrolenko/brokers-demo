package vfrolenko.stand.kafka.consumer;

import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.OffsetSpec;
import org.apache.kafka.clients.admin.RecordsToDelete;
import org.apache.kafka.common.TopicPartition;
import org.springframework.stereotype.Component;
import vfrolenko.stand.kafka.common.KafkaStandTopology;
import vfrolenko.stand.kafka.common.config.KafkaStandProperties;

import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Deletes records left over from an interrupted run, so that they are not counted again.
 */
@Component
public class TopicCleaner {

    private final Admin admin;
    private final int partitions;

    public TopicCleaner(Admin admin, KafkaStandProperties properties) {
        this.admin = admin;
        this.partitions = properties.kafka().topic().partitions();
    }

    void deleteExistingRecords() {
        Map<TopicPartition, OffsetSpec> latest = IntStream.range(0, partitions)
                .mapToObj(partition -> new TopicPartition(KafkaStandTopology.TOPIC, partition))
                .collect(Collectors.toMap(Function.identity(), partition -> OffsetSpec.latest()));
        try {
            Map<TopicPartition, RecordsToDelete> toDelete = admin.listOffsets(latest).all().get()
                    .entrySet().stream()
                    .collect(Collectors.toMap(Map.Entry::getKey,
                            entry -> RecordsToDelete.beforeOffset(entry.getValue().offset())));
            admin.deleteRecords(toDelete).all().get();
        } catch (ExecutionException e) {
            throw new IllegalStateException("Failed to delete old records", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while deleting old records", e);
        }
    }
}
