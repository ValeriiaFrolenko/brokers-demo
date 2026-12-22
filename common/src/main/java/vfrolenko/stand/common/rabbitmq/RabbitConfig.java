package vfrolenko.stand.common.rabbitmq;

import com.rabbitmq.client.BuiltinExchangeType;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;
import vfrolenko.stand.common.config.ConnectionSettings;
import vfrolenko.stand.common.config.QueueSettings;
import vfrolenko.stand.common.config.StandProperties;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeoutException;

@Configuration
@EnableConfigurationProperties(StandProperties.class)
public class RabbitConfig {

    @Bean(destroyMethod = "shutdown")
    ExecutorService rabbitExecutor() {
        return Executors.newSingleThreadExecutor();
    }

    @Bean(destroyMethod = "close")
    Connection rabbitConnection(StandProperties properties,
                                ExecutorService rabbitExecutor,
                                @Value("${spring.application.name}") String applicationName)
            throws IOException, TimeoutException {
        ConnectionSettings settings = properties.rabbitmq().connection();
        ConnectionFactory factory = new ConnectionFactory();
        factory.setHost(settings.host());
        factory.setPort(settings.port());
        factory.setUsername(settings.username());
        factory.setPassword(settings.password());
        factory.setSharedExecutor(rabbitExecutor);
        return factory.newConnection(applicationName);
    }

    @Bean(destroyMethod = "close")
    Channel rabbitChannel(Connection connection, StandProperties properties) throws IOException {
        Channel channel = connection.createChannel();
        declareTopology(channel, properties.rabbitmq().queue());
        return channel;
    }

    @Bean
    JsonMapper jsonMapper() {
        return JsonMapper.builder().build();
    }

    private static void declareTopology(Channel channel, QueueSettings queue) throws IOException {
        Map<String, Object> arguments = new HashMap<>();
        arguments.put("x-queue-type", queue.type().argument());
        if (queue.singleActiveConsumer()) {
            arguments.put("x-single-active-consumer", true);
        }

        channel.exchangeDeclare(StandTopology.EXCHANGE, BuiltinExchangeType.DIRECT, true);
        // exclusive is always false: the queue is shared by two applications, which use two separate connections
        // auto-delete: the broker removes the queue with its leftovers once the last consumer is gone
        channel.queueDeclare(StandTopology.QUEUE, true, false, true, arguments);
        channel.queueBind(StandTopology.QUEUE, StandTopology.EXCHANGE, StandTopology.ROUTING_KEY);
    }
}
