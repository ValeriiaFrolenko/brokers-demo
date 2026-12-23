package vfrolenko.stand.rabbit.consumer;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Delivery;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import vfrolenko.stand.common.BenchmarkMessage;
import vfrolenko.stand.rabbit.config.config.ConsumerSettings;
import vfrolenko.stand.rabbit.config.config.RabbitStandProperties;
import vfrolenko.stand.rabbit.config.RabbitStandTopology;
import vfrolenko.stand.common.stats.LatencyStats;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.concurrent.CountDownLatch;

@Component
public class MessageConsumer implements SmartLifecycle {

    private static final Logger log = LoggerFactory.getLogger(MessageConsumer.class);

    private final Channel channel;
    private final JsonMapper jsonMapper;
    private final ConsumerSettings settings;
    private final Acknowledger acknowledger;
    private final LatencyStats latency = new LatencyStats();
    private final CountDownLatch expectedMessages;

    private volatile String consumerTag;
    private volatile boolean running;

    public MessageConsumer(Channel channel, JsonMapper jsonMapper, RabbitStandProperties standProperties) {
        this.channel = channel;
        this.jsonMapper = jsonMapper;
        this.settings = standProperties.rabbitmq().consumer();
        this.acknowledger = new Acknowledger(channel, settings.ack().batchSize());
        this.expectedMessages = new CountDownLatch(standProperties.load().count());
    }

    @Override
    public void start() {
        boolean autoAck = settings.autoAck();
        try {
            if (!autoAck) {
                channel.basicQos(settings.prefetch().count());
            }
            consumerTag = channel.basicConsume(RabbitStandTopology.QUEUE, autoAck,
                    (tag, delivery) -> handle(delivery), tag -> {
                    });
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        running = true;
    }

    /**
     * Blocks until stand.load.count messages have been delivered and handled.
     */
    void awaitExpectedMessages() throws InterruptedException {
        expectedMessages.await();
    }

    @Override
    public void stop() {
        if (!running) {
            return;
        }
        running = false;
        try {
            channel.basicCancel(consumerTag);
            acknowledger.flush();
        } catch (IOException e) {
            log.warn("Failed to cancel consumer {}", consumerTag, e);
        }
        System.out.println(latency.summary());
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    private void handle(Delivery delivery) throws IOException {
        long receiveTimeMs = System.currentTimeMillis();
        long deliveryTag = delivery.getEnvelope().getDeliveryTag();
        try {
            process(delivery.getBody(), receiveTimeMs);
        } catch (Exception e) {
            log.error("Failed to process delivery {}", deliveryTag, e);
            if (!settings.autoAck()) {
                channel.basicNack(deliveryTag, false, false);
            }
            expectedMessages.countDown();
            return;
        }
        if (!settings.autoAck()) {
            acknowledger.acknowledge(deliveryTag);
        }
        expectedMessages.countDown();
    }

    private void process(byte[] body, long receiveTimeMs) {
        BenchmarkMessage message = jsonMapper.readValue(body, BenchmarkMessage.class);
        latency.record(receiveTimeMs - message.createdAt().toEpochMilli());
        log.debug("Received message {}", message.id());
    }
}
