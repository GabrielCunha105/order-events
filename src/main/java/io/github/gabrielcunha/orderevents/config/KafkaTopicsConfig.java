package io.github.gabrielcunha.orderevents.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicsConfig {
    public static final String ORDERS_V1 = "orders.v1";

    @Bean
    public NewTopic ordersTopic() {
        return TopicBuilder.name(ORDERS_V1)
                .partitions(3)
                .replicas(1)
                .build();
    }
}
