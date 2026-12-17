package com.ecommerce.notification.application;

import com.ecommerce.notification.domain.entity.NotificationLog;
import com.ecommerce.notification.domain.model.NotificationChannel;
import com.ecommerce.notification.domain.model.NotificationStatus;
import com.ecommerce.notification.web.dto.NotificationDtos.NotificationLogResponse;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationMapperTest {

    @Test
    void shouldMapNotificationLogEntityToResponseDto() {
        NotificationMapper mapper = Mappers.getMapper(NotificationMapper.class);
        Instant now = Instant.now();
        NotificationLog entity = NotificationLog.recordSent(
                NotificationChannel.IN_APP,
                "superadmin",
                "Export Ready",
                "Orders XLSX report is ready",
                "EXPORT_READY",
                "job-42",
                now
        );

        NotificationLogResponse dto = mapper.toResponse(entity);

        assertThat(dto.id()).isEqualTo(entity.getId());
        assertThat(dto.channel()).isEqualTo(NotificationChannel.IN_APP);
        assertThat(dto.recipient()).isEqualTo("superadmin");
        assertThat(dto.subject()).isEqualTo("Export Ready");
        assertThat(dto.body()).isEqualTo("Orders XLSX report is ready");
        assertThat(dto.status()).isEqualTo(NotificationStatus.SENT);
        assertThat(dto.templateCode()).isEqualTo("EXPORT_READY");
        assertThat(dto.referenceId()).isEqualTo("job-42");
        assertThat(dto.createdAt()).isEqualTo(now);
        assertThat(dto.sentAt()).isEqualTo(now);
    }
}