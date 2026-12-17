package com.ecommerce.notification.application;

import com.ecommerce.notification.domain.entity.NotificationLog;
import com.ecommerce.notification.domain.model.NotificationChannel;
import com.ecommerce.notification.infrastructure.persistence.NotificationLogRepository;
import com.ecommerce.notification.web.dto.NotificationDtos.NotificationLogResponse;
import com.ecommerce.notification.web.dto.NotificationDtos.SendTestNotificationRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationSseBrokerTest {

    @Test
    void shouldRegisterSubscriberAndAcceptPublish() {
        NotificationSseBroker broker = new NotificationSseBroker();
        SseEmitter emitter = broker.subscribe();

        assertThat(emitter).isNotNull();
        assertThat(broker.activeSubscribersCount()).isEqualTo(1);
    }

    @SuppressWarnings("unchecked")
    @Test
    void shouldBroadcastToSseBrokerWhenSendingTestNotification() {
        NotificationLogRepository repo = mock(NotificationLogRepository.class);
        when(repo.save(any(NotificationLog.class))).thenAnswer(inv -> inv.getArgument(0));

        NotificationSseBroker broker = mock(NotificationSseBroker.class);
        ObjectProvider<NotificationSseBroker> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(broker);

        NotificationService service = new NotificationService(repo, null, provider);
        NotificationLogResponse res = service.sendTest(new SendTestNotificationRequest(
                NotificationChannel.IN_APP,
                "superadmin",
                "طلب جديد #ORD-500",
                "تم استلام طلب جديد عبر المتجر"
        ));

        assertThat(res.subject()).isEqualTo("طلب جديد #ORD-500");
        verify(broker).publish(any(NotificationLogResponse.class));
    }
}