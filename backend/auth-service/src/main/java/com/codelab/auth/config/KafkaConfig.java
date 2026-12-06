package com.codelab.auth.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    @Bean
    public NewTopic userRegisteredTopic() {
        return TopicBuilder.name("user.registered")
                .partitions(1)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic userStatsUpdatedTopic() {
        return TopicBuilder.name("user.stats.updated")
                .partitions(1)
                .replicas(1)
                .build();
    }
}
