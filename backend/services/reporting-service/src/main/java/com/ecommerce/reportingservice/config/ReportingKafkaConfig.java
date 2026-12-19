package com.ecommerce.reportingservice.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class ReportingKafkaConfig {

    @Bean
    public NewTopic auditEventsTopic(
            @Value("${app.kafka.topics.audit-events:ecommerce.audit.events}") String topic
    ) {
        return TopicBuilder.name(topic).partitions(3).replicas(1).build();
    }
}