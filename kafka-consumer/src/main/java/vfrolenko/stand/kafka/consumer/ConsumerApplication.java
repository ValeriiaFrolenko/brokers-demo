package vfrolenko.stand.kafka.consumer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Import;
import vfrolenko.stand.kafka.common.KafkaConfig;

@SpringBootApplication
@Import(KafkaConfig.class)
public class ConsumerApplication {

    public static void main(String[] args) {
        ConfigurableApplicationContext context = SpringApplication.run(ConsumerApplication.class, args);
        context.getBean(MessageConsumer.class).awaitExpectedMessages();
        System.exit(SpringApplication.exit(context));
    }
}
