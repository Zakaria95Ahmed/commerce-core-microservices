package com.ecommerce.notificationservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = {
        "com.ecommerce.notificationservice",
        "com.ecommerce.notification",
        "com.ecommerce.sharedweb"
})
@EntityScan(basePackages = "com.ecommerce.notification.domain.entity")
@EnableJpaRepositories(basePackages = "com.ecommerce.notification.infrastructure.persistence")
@EnableScheduling
@EnableKafka
public class NotificationServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(NotificationServiceApplication.class, args);
    }
}