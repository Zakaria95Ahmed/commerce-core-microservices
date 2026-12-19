package com.ecommerce.reportingservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = {
        "com.ecommerce.reportingservice",
        "com.ecommerce.reporting",
        "com.ecommerce.sharedweb"
})
@EntityScan(basePackages = "com.ecommerce.reporting.domain.entity")
@EnableJpaRepositories(basePackages = "com.ecommerce.reporting.infrastructure.persistence")
public class ReportingServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ReportingServiceApplication.class, args);
    }
}