package vfrolenko.stand.rabbit.consumer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Import;
import vfrolenko.stand.rabbit.config.RabbitConfig;

@SpringBootApplication
@Import(RabbitConfig.class)
public class ConsumerApplication {

    public static void main(String[] args) throws InterruptedException {
        ConfigurableApplicationContext context = SpringApplication.run(ConsumerApplication.class, args);
        context.getBean(MessageConsumer.class).awaitExpectedMessages();
        System.exit(SpringApplication.exit(context));
    }
}
