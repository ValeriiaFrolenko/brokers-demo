package vfrolenko.stand.common;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeoutException;

import vfrolenko.stand.common.StandProperties.ConnectionSettings;
import vfrolenko.stand.common.StandProperties.ExchangeSettings;
import vfrolenko.stand.common.StandProperties.QueueSettings;
import vfrolenko.stand.common.StandProperties.RabbitmqSettings;

@Configuration
@EnableConfigurationProperties(StandProperties.class)
public class RabbitConfig {

    @Bean(destroyMethod = "shutdown")
    ExecutorService rabbitExecutor(StandProperties properties) {
        return Executors.newFixedThreadPool(properties.rabbitmq().connection().executorThreads());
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
        factory.setVirtualHost(settings.virtualHost());
        factory.setRequestedHeartbeat(settings.heartbeatSeconds());
        factory.setAutomaticRecoveryEnabled(settings.recovery().automatic());
        factory.setTopologyRecoveryEnabled(settings.recovery().topology());
        factory.setNetworkRecoveryInterval(settings.recovery().networkIntervalMs().intValue());
        factory.setSharedExecutor(rabbitExecutor);
        return factory.newConnection(applicationName);
    }

    @Bean(destroyMethod = "close")
    Channel rabbitChannel(Connection connection, StandProperties properties) throws IOException {
        RabbitmqSettings rabbit = properties.rabbitmq();
        ExchangeSettings exchange = rabbit.exchange();
        QueueSettings queue = rabbit.queue();

        Map<String, Object> arguments = new HashMap<>();
        arguments.put("x-queue-type", queue.type().argument());
        if (queue.singleActiveConsumer()) {
            arguments.put("x-single-active-consumer", true);
        }

        Channel channel = connection.createChannel();
        channel.exchangeDeclare(exchange.name(), exchange.type(), exchange.durable());
        // exclusive is always false: the queue is shared by two services, which use two separate connections
        channel.queueDeclare(queue.name(), queue.durable(), false, queue.autoDelete(), arguments);
        channel.queueBind(queue.name(), exchange.name(), rabbit.routingKey());
        return channel;
    }

    @Bean
    JsonMapper jsonMapper() {
        return JsonMapper.builder().build();
    }
}
