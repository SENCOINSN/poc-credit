package com.sid.gl.config;

import com.sid.gl.notification.NotificationProperties;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
@EnableKafka
@EnableConfigurationProperties(NotificationProperties.class)
public class KafkaConfig {

    @Bean
    public NewTopic mailNotificationTopic(NotificationProperties properties) {
        return TopicBuilder.name(properties.kafka().topic())
                .partitions(3)
                .replicas(1)
                .build();
    }
}
