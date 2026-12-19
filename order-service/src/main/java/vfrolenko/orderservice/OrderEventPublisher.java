package vfrolenko.orderservice;

import com.rabbitmq.client.AMQP;
import com.rabbitmq.client.Channel;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.UncheckedIOException;

@Component
public class OrderEventPublisher {

    private static final AMQP.BasicProperties PROPERTIES = new AMQP.BasicProperties.Builder()
            .contentType("application/json")
            .deliveryMode(2)
            .build();

    private final Channel channel;
    private final JsonMapper jsonMapper;

    public OrderEventPublisher(Channel channel, JsonMapper jsonMapper) {
        this.channel = channel;
        this.jsonMapper = jsonMapper;
    }

    public void publish(OrderCreatedEvent event) {
        try {
            channel.basicPublish(RabbitConfig.EXCHANGE, RabbitConfig.ROUTING_KEY,
                    PROPERTIES, jsonMapper.writeValueAsBytes(event));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
