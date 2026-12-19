package com.ecommerce.notificationservice.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class NotificationKafkaConfig {

    @Bean
    public NewTopic orderingEventsTopic(
            @Value("${app.kafka.topics.ordering-events:ecommerce.ordering.events}") String topic
    ) {
        return TopicBuilder.name(topic).partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic orderingEventsDltTopic(
            @Value("${app.kafka.topics.ordering-events:ecommerce.ordering.events}") String topic
    ) {
        return TopicBuilder.name(topic + ".DLT").partitions(1).replicas(1).build();
    }

    @Bean
    public NewTopic notificationCommandsTopic(
            @Value("${app.kafka.topics.notification-commands:ecommerce.notification.commands}") String topic
    ) {
        return TopicBuilder.name(topic).partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic notificationCommandsDltTopic(
            @Value("${app.kafka.topics.notification-commands:ecommerce.notification.commands}") String topic
    ) {
        return TopicBuilder.name(topic + ".DLT").partitions(1).replicas(1).build();
    }

    @Bean
    public CommonErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> kafkaTemplate) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                kafkaTemplate,
                (record, ex) -> new TopicPartition(record.topic() + ".DLT", 0)
        );
        // 3 retries with 1s backoff, then route poison message to <topic>.DLT
        return new DefaultErrorHandler(recoverer, new FixedBackOff(1_000L, 3L));
    }
}