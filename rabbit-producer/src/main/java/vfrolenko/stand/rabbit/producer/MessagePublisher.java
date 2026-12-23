package vfrolenko.stand.rabbit.producer;

import com.rabbitmq.client.AMQP;
import com.rabbitmq.client.Channel;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import vfrolenko.stand.common.BenchmarkMessage;
import vfrolenko.stand.rabbit.config.config.PublisherSettings;
import vfrolenko.stand.rabbit.config.config.RabbitStandProperties;
import vfrolenko.stand.rabbit.config.RabbitStandTopology;
import vfrolenko.stand.rabbit.producer.confirm.ConfirmStrategies;
import vfrolenko.stand.rabbit.producer.confirm.ConfirmStrategy;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.concurrent.TimeoutException;

@Component
public class MessagePublisher {

    private final Channel channel;
    private final JsonMapper jsonMapper;
    private final AMQP.BasicProperties properties;
    private final ConfirmStrategy confirms;

    public MessagePublisher(Channel channel, JsonMapper jsonMapper, RabbitStandProperties standProperties)
            throws IOException {
        PublisherSettings publisher = standProperties.rabbitmq().publisher();
        this.channel = channel;
        this.jsonMapper = jsonMapper;
        this.properties = new AMQP.BasicProperties.Builder()
                .contentType("application/json")
                .deliveryMode(publisher.persistent() ? 2 : 1)
                .build();
        this.confirms = ConfirmStrategies.create(channel, publisher.confirms());
    }

    public void publish(BenchmarkMessage message) {
        byte[] body = jsonMapper.writeValueAsBytes(message);
        try {
            confirms.beforePublish();
            channel.basicPublish(RabbitStandTopology.EXCHANGE, RabbitStandTopology.ROUTING_KEY, properties, body);
            confirms.afterPublish();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while publishing", e);
        } catch (TimeoutException e) {
            throw new IllegalStateException("Timed out waiting for publisher confirms", e);
        }
    }

    /**
     * Waits for confirms of everything published so far.
     */
    public void flush() {
        try {
            confirms.flush();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for confirms", e);
        } catch (TimeoutException e) {
            throw new IllegalStateException("Timed out waiting for publisher confirms", e);
        }
    }
}
