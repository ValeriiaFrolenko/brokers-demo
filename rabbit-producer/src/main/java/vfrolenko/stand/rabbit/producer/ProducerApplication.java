package vfrolenko.stand.rabbit.producer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;
import vfrolenko.stand.rabbit.config.RabbitConfig;

@SpringBootApplication
@Import(RabbitConfig.class)
public class ProducerApplication {

    public static void main(String[] args) {
        System.exit(SpringApplication.exit(SpringApplication.run(ProducerApplication.class, args)));
    }
}
