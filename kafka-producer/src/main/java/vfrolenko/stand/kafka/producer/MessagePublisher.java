package vfrolenko.stand.kafka.producer;

import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import vfrolenko.stand.common.BenchmarkMessage;
import vfrolenko.stand.kafka.common.KafkaStandTopology;
import vfrolenko.stand.kafka.common.config.KafkaSettings;
import vfrolenko.stand.kafka.common.config.KafkaStandProperties;

import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Sends asynchronously; flush() waits until every record is acknowledged or failed.
 */
@Component
public class MessagePublisher implements DisposableBean {

    private final KafkaProducer<byte[], byte[]> producer;
    private final JsonMapper jsonMapper;
    private final AtomicReference<Exception> failure = new AtomicReference<>();

    public MessagePublisher(JsonMapper jsonMapper, KafkaStandProperties properties) {
        KafkaSettings settings = properties.kafka();
        this.jsonMapper = jsonMapper;
        this.producer = new KafkaProducer<>(Map.<String, Object>of(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, settings.bootstrapServers(),
                ProducerConfig.ACKS_CONFIG, settings.producer().acks(),
                ProducerConfig.BATCH_SIZE_CONFIG, settings.producer().batchSize(),
                ProducerConfig.LINGER_MS_CONFIG, settings.producer().lingerMs()),
                new ByteArraySerializer(), new ByteArraySerializer());
    }

    public void publish(BenchmarkMessage message) {
        byte[] body = jsonMapper.writeValueAsBytes(message);
        producer.send(new ProducerRecord<>(KafkaStandTopology.TOPIC, body), (metadata, exception) -> {
            if (exception != null) {
                failure.compareAndSet(null, exception);
            }
        });
    }

    public void flush() {
        producer.flush();
        Exception exception = failure.get();
        if (exception != null) {
            throw new IllegalStateException("Failed to publish", exception);
        }
    }

    @Override
    public void destroy() {
        producer.close();
    }
}
