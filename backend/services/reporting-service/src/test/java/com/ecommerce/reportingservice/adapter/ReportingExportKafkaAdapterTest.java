package com.ecommerce.reportingservice.adapter;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReportingExportKafkaAdapterTest {

    @SuppressWarnings("unchecked")
    @Test
    void publishesExportReadyCommandAndAuditEventToKafkaTopics() {
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        KafkaTemplate<String, String> kafkaTemplate = mock(KafkaTemplate.class);
        CompletableFuture<SendResult<String, String>> okFuture = CompletableFuture.completedFuture(null);
        when(kafkaTemplate.send(anyString(), anyString(), anyString())).thenReturn(okFuture);

        ReportingExportKafkaAdapter adapter = new ReportingExportKafkaAdapter(
                jdbcTemplate,
                kafkaTemplate,
                "ecommerce.notification.commands",
                "ecommerce.audit.events"
        );

        UUID jobId = UUID.randomUUID();
        adapter.notifyExportReady(jobId, "ORDERS", "XLSX", "orders-2026-12-19.xlsx", "superadmin");

        ArgumentCaptor<String> notifPayload = ArgumentCaptor.forClass(String.class);
        verify(kafkaTemplate).send(eq("ecommerce.notification.commands"), eq(jobId.toString()), notifPayload.capture());
        assertThat(notifPayload.getValue())
                .contains("\"eventType\":\"EXPORT_READY\"")
                .contains("\"channel\":\"IN_APP\"")
                .contains("\"recipient\":\"superadmin\"")
                .contains("\"referenceId\":\"" + jobId + "\"");

        adapter.recordExportAudit(jobId, "ORDERS", "XLSX", 42, "superadmin");

        ArgumentCaptor<String> auditPayload = ArgumentCaptor.forClass(String.class);
        verify(kafkaTemplate).send(eq("ecommerce.audit.events"), eq(jobId.toString()), auditPayload.capture());
        assertThat(auditPayload.getValue())
                .contains("\"action\":\"SERVER_EXPORT_ORDERS_XLSX\"")
                .contains("\"resourceId\":\"" + jobId + "\"");
    }
}