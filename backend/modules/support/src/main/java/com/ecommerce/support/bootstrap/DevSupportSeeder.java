package com.ecommerce.support.bootstrap;

import com.ecommerce.support.domain.entity.SupportTicket;
import com.ecommerce.support.domain.model.TicketPriority;
import com.ecommerce.support.infrastructure.persistence.SupportTicketRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Component
@Profile("dev")
public class DevSupportSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DevSupportSeeder.class);
    private final SupportTicketRepository repository;

    public DevSupportSeeder(SupportTicketRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }
        SupportTicket ticket = SupportTicket.open(
                "TKT-20261214-DEMO01",
                "عميل تجريبي",
                "customer@store.eg",
                "01001234567",
                null,
                "استفسار عن مدة التوصيل لمحافظة الشرقية",
                "هل يتوفر توصيل سريع خلال 24 ساعة لمركز أبو كبير؟",
                TicketPriority.NORMAL,
                Instant.now()
        );
        repository.save(ticket);
        log.info("Seeded sample dev support ticket TKT-20261214-DEMO01.");
    }
}