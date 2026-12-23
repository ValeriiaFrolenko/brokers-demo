package vfrolenko.stand.kafka.config;

import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.errors.TopicExistsException;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;
import vfrolenko.stand.kafka.config.config.KafkaSettings;
import vfrolenko.stand.kafka.config.config.KafkaStandProperties;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;

@Configuration
@EnableConfigurationProperties(KafkaStandProperties.class)
public class KafkaConfig {

    @Bean(destroyMethod = "close")
    Admin kafkaAdmin(KafkaStandProperties properties) throws ExecutionException, InterruptedException {
        KafkaSettings settings = properties.kafka();
        Admin admin = Admin.create(Map.<String, Object>of(
                AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, settings.bootstrapServers()));
        declareTopic(admin, settings.topic().partitions());
        return admin;
    }

    @Bean
    JsonMapper jsonMapper() {
        return JsonMapper.builder().build();
    }

    private static void declareTopic(Admin admin, int partitions) throws ExecutionException, InterruptedException {
        NewTopic topic = new NewTopic(KafkaStandTopology.TOPIC, partitions, (short) 1);
        try {
            admin.createTopics(List.of(topic)).all().get();
        } catch (ExecutionException e) {
            if (!(e.getCause() instanceof TopicExistsException)) {
                throw e;
            }
            requirePartitions(admin, partitions);
        }
    }

    private static void requirePartitions(Admin admin, int expected)
            throws ExecutionException, InterruptedException {
        int actual = admin.describeTopics(List.of(KafkaStandTopology.TOPIC))
                .allTopicNames().get()
                .get(KafkaStandTopology.TOPIC)
                .partitions().size();
        if (actual != expected) {
            throw new IllegalStateException(("Topic %s has %d partitions, configured %d. "
                    + "Recreate the broker: docker compose -f compose.kafka.yaml down")
                    .formatted(KafkaStandTopology.TOPIC, actual, expected));
        }
    }
}
