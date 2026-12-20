package vfrolenko.stand.common;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Locale;

/**
 * Typed view of stand.yml. There are no defaults in code: a missing key stops the application at startup.
 */
@ConfigurationProperties(prefix = "stand")
public record StandProperties(RabbitmqSettings rabbitmq) {

    public StandProperties {
        rabbitmq = required(rabbitmq, "stand.rabbitmq");
    }

    public enum QueueType {
        CLASSIC, QUORUM;

        public String argument() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public enum ConfirmMode {
        PER_MESSAGE, BATCH, ASYNC
    }

    public record RabbitmqSettings(
            ConnectionSettings connection,
            ExchangeSettings exchange,
            QueueSettings queue,
            String routingKey,
            PublisherSettings publisher,
            ConsumerSettings consumer) {

        public RabbitmqSettings {
            connection = required(connection, "stand.rabbitmq.connection");
            exchange = required(exchange, "stand.rabbitmq.exchange");
            queue = required(queue, "stand.rabbitmq.queue");
            routingKey = required(routingKey, "stand.rabbitmq.routing-key");
            publisher = required(publisher, "stand.rabbitmq.publisher");
            consumer = required(consumer, "stand.rabbitmq.consumer");
        }
    }

    public record ConnectionSettings(
            String host,
            Integer port,
            String username,
            String password,
            String virtualHost,
            Integer heartbeatSeconds,
            Integer executorThreads,
            RecoverySettings recovery) {

        public ConnectionSettings {
            host = required(host, "stand.rabbitmq.connection.host");
            port = required(port, "stand.rabbitmq.connection.port");
            username = required(username, "stand.rabbitmq.connection.username");
            password = required(password, "stand.rabbitmq.connection.password");
            virtualHost = required(virtualHost, "stand.rabbitmq.connection.virtual-host");
            heartbeatSeconds = required(heartbeatSeconds, "stand.rabbitmq.connection.heartbeat-seconds");
            executorThreads = required(executorThreads, "stand.rabbitmq.connection.executor-threads");
            recovery = required(recovery, "stand.rabbitmq.connection.recovery");
            if (heartbeatSeconds < 0) {
                throw new IllegalArgumentException("stand.rabbitmq.connection.heartbeat-seconds must not be negative");
            }
            if (executorThreads < 1) {
                throw new IllegalArgumentException("stand.rabbitmq.connection.executor-threads must be at least 1");
            }
        }
    }

    public record RecoverySettings(Boolean automatic, Boolean topology, Integer networkIntervalMs) {

        public RecoverySettings {
            automatic = required(automatic, "stand.rabbitmq.connection.recovery.automatic");
            topology = required(topology, "stand.rabbitmq.connection.recovery.topology");
            networkIntervalMs = required(networkIntervalMs, "stand.rabbitmq.connection.recovery.network-interval-ms");
            if (networkIntervalMs < 1) {
                throw new IllegalArgumentException(
                        "stand.rabbitmq.connection.recovery.network-interval-ms must be positive");
            }
        }
    }

    public record ExchangeSettings(String name, String type, Boolean durable) {

        public ExchangeSettings {
            name = required(name, "stand.rabbitmq.exchange.name");
            type = required(type, "stand.rabbitmq.exchange.type");
            durable = required(durable, "stand.rabbitmq.exchange.durable");
        }
    }

    public record QueueSettings(
            String name,
            Boolean durable,
            Boolean autoDelete,
            QueueType type,
            Boolean singleActiveConsumer) {

        public QueueSettings {
            name = required(name, "stand.rabbitmq.queue.name");
            durable = required(durable, "stand.rabbitmq.queue.durable");
            autoDelete = required(autoDelete, "stand.rabbitmq.queue.auto-delete");
            type = required(type, "stand.rabbitmq.queue.type");
            singleActiveConsumer = required(singleActiveConsumer, "stand.rabbitmq.queue.single-active-consumer");
            if (type == QueueType.QUORUM && !durable) {
                throw new IllegalArgumentException("stand.rabbitmq.queue: a quorum queue must be durable");
            }
        }
    }

    public record PublisherSettings(Boolean persistent, Boolean mandatory, ConfirmSettings confirms) {

        public PublisherSettings {
            persistent = required(persistent, "stand.rabbitmq.publisher.persistent");
            mandatory = required(mandatory, "stand.rabbitmq.publisher.mandatory");
            confirms = required(confirms, "stand.rabbitmq.publisher.confirms");
        }
    }

    public record ConfirmSettings(
            Boolean enabled,
            ConfirmMode mode,
            Integer batchSize,
            Integer maxInFlight,
            Integer timeoutMs) {

        public ConfirmSettings {
            enabled = required(enabled, "stand.rabbitmq.publisher.confirms.enabled");
            mode = required(mode, "stand.rabbitmq.publisher.confirms.mode");
            batchSize = required(batchSize, "stand.rabbitmq.publisher.confirms.batch-size");
            maxInFlight = required(maxInFlight, "stand.rabbitmq.publisher.confirms.max-in-flight");
            timeoutMs = required(timeoutMs, "stand.rabbitmq.publisher.confirms.timeout-ms");
            if (batchSize < 1 || maxInFlight < 1 || timeoutMs < 1) {
                throw new IllegalArgumentException(
                        "stand.rabbitmq.publisher.confirms: batch-size, max-in-flight and timeout-ms must be positive");
            }
        }
    }

    public record ConsumerSettings(
            String tag,
            Boolean autoAck,
            PrefetchSettings prefetch,
            AckSettings ack,
            Boolean nackRequeue) {

        public ConsumerSettings {
            tag = required(tag, "stand.rabbitmq.consumer.tag");
            autoAck = required(autoAck, "stand.rabbitmq.consumer.auto-ack");
            prefetch = required(prefetch, "stand.rabbitmq.consumer.prefetch");
            ack = required(ack, "stand.rabbitmq.consumer.ack");
            nackRequeue = required(nackRequeue, "stand.rabbitmq.consumer.nack-requeue");
        }
    }

    public record PrefetchSettings(Integer count, Boolean global) {

        public PrefetchSettings {
            count = required(count, "stand.rabbitmq.consumer.prefetch.count");
            global = required(global, "stand.rabbitmq.consumer.prefetch.global");
            if (count < 0 || count > 65535) {
                throw new IllegalArgumentException("stand.rabbitmq.consumer.prefetch.count must be between 0 and 65535");
            }
        }
    }

    public record AckSettings(Boolean multiple, Integer batchSize) {

        public AckSettings {
            multiple = required(multiple, "stand.rabbitmq.consumer.ack.multiple");
            batchSize = required(batchSize, "stand.rabbitmq.consumer.ack.batch-size");
            if (batchSize < 1) {
                throw new IllegalArgumentException("stand.rabbitmq.consumer.ack.batch-size must be at least 1");
            }
            if (batchSize > 1 && !multiple) {
                throw new IllegalArgumentException(
                        "stand.rabbitmq.consumer.ack: batch-size above 1 requires multiple: true");
            }
        }
    }

    private static <T> T required(T value, String key) {
        if (value == null) {
            throw new IllegalStateException("Missing required configuration key: " + key);
        }
        return value;
    }
}
