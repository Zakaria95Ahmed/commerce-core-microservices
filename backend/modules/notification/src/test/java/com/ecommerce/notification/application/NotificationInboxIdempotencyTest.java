package com.ecommerce.notification.application;

import com.ecommerce.notification.domain.entity.NotificationInboxEvent;
import com.ecommerce.notification.domain.entity.NotificationLog;
import com.ecommerce.notification.infrastructure.persistence.NotificationInboxRepository;
import com.ecommerce.notification.infrastructure.persistence.NotificationLogRepository;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationInboxIdempotencyTest {

    @Test
    void processesEventOnceAndIgnoresDuplicateReplay() {
        NotificationLogRepository logRepo = mock(NotificationLogRepository.class);
        NotificationInboxRepository inboxRepo = mock(NotificationInboxRepository.class);
        NotificationService service = new NotificationService(logRepo, inboxRepo);

        UUID eventId = UUID.randomUUID();
        when(inboxRepo.existsById(eventId)).thenReturn(false).thenReturn(true);

        boolean first = service.dispatchIdempotent(
                eventId, "OrderPlaced", "EMAIL", "buyer@store.eg", "Subject", "Body", "ORDER_PLACED", "ORD-1"
        );
        boolean replay = service.dispatchIdempotent(
                eventId, "OrderPlaced", "EMAIL", "buyer@store.eg", "Subject", "Body", "ORDER_PLACED", "ORD-1"
        );

        assertThat(first).isTrue();
        assertThat(replay).isFalse();
        verify(inboxRepo, times(1)).save(any(NotificationInboxEvent.class));
        verify(logRepo, times(1)).save(any(NotificationLog.class));
    }
}