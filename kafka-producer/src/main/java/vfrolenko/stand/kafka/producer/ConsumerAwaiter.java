package vfrolenko.stand.kafka.producer;

import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.ConsumerGroupDescription;
import org.apache.kafka.common.errors.GroupIdNotFoundException;
import org.springframework.stereotype.Component;
import vfrolenko.stand.kafka.config.KafkaStandTopology;
import vfrolenko.stand.kafka.config.config.KafkaStandProperties;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.ExecutionException;

/**
 * Blocks until every partition is assigned and the expected consumers share them,
 * so that consumer startup time does not count as latency.
 */
@Component
public class ConsumerAwaiter {

    private static final Duration TIMEOUT = Duration.ofSeconds(60);
    private static final Duration POLL_INTERVAL = Duration.ofMillis(100);

    private final Admin admin;
    private final int partitions;
    private final int busyConsumers;

    public ConsumerAwaiter(Admin admin, KafkaStandProperties properties) {
        this.admin = admin;
        this.partitions = properties.kafka().topic().partitions();
        this.busyConsumers = Math.min(properties.kafka().consumer().count(), partitions);
    }

    public void awaitConsumers() {
        long deadlineNanos = System.nanoTime() + TIMEOUT.toNanos();
        try {
            while (!isGroupReady()) {
                if (System.nanoTime() > deadlineNanos) {
                    throw new IllegalStateException("Consumers were not ready within " + TIMEOUT.toSeconds() + "s");
                }
                Thread.sleep(POLL_INTERVAL.toMillis());
            }
        } catch (ExecutionException e) {
            throw new IllegalStateException("Failed to describe the consumer group", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for consumers", e);
        }
    }

    private boolean isGroupReady() throws ExecutionException, InterruptedException {
        ConsumerGroupDescription group;
        try {
            group = admin.describeConsumerGroups(List.of(KafkaStandTopology.GROUP))
                    .all().get()
                    .get(KafkaStandTopology.GROUP);
        } catch (ExecutionException e) {
            if (e.getCause() instanceof GroupIdNotFoundException) {
                return false;
            }
            throw e;
        }
        long assigned = group.members().stream()
                .mapToLong(member -> member.assignment().topicPartitions().size())
                .sum();
        long busy = group.members().stream()
                .filter(member -> !member.assignment().topicPartitions().isEmpty())
                .count();
        return assigned == partitions && busy >= busyConsumers;
    }
}
