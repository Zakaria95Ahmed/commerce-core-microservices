package com.ecommerce.support;

import com.ecommerce.support.domain.entity.SupportTicket;
import com.ecommerce.support.domain.model.TicketPriority;
import com.ecommerce.support.domain.model.TicketStatus;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class SupportTicketTest {

    @Test
    void shouldMoveFromOpenToInProgressOnFirstStaffReply() {
        Instant now = Instant.now();
        SupportTicket ticket = SupportTicket.open(
                "TKT-001", "أحمد", "a@store.eg", "0100", null,
                "استفسار", "تفاصيل", TicketPriority.HIGH, now
        );
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.OPEN);

        ticket.addReply("superadmin", "STAFF", "نعم، التوصيل متاح خلال 24 ساعة.", now.plusSeconds(30));
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
        assertThat(ticket.getReplies()).hasSize(1);
    }
}