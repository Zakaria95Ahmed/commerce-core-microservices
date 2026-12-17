package com.ecommerce.erp.bootstrap;

import com.ecommerce.erp.domain.entity.Supplier;
import com.ecommerce.erp.infrastructure.persistence.SupplierRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Component
@Profile("dev")
public class DevErpSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DevErpSeeder.class);
    private final SupplierRepository supplierRepository;

    public DevErpSeeder(SupplierRepository supplierRepository) {
        this.supplierRepository = supplierRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Instant now = Instant.now();
        if (!supplierRepository.existsByCodeIgnoreCase("SUP-EG-001")) {
            supplierRepository.save(Supplier.create(
                    "SUP-EG-001",
                    "شركة الدلتا للتوريدات التقنية",
                    "Delta Tech Distribution",
                    "م. كريم محمود",
                    "+201001112233",
                    "sales@deltatech.eg",
                    "القاهرة - مدينة نصر",
                    now
            ));
        }
        if (!supplierRepository.existsByCodeIgnoreCase("SUP-EG-002")) {
            supplierRepository.save(Supplier.create(
                    "SUP-EG-002",
                    "النيل للأجهزة الذكية والملحقات",
                    "Nile Smart Devices Trading",
                    "أ. حسام الدين",
                    "+201112223344",
                    "orders@nilesmart.eg",
                    "الجيزة - المهندسين",
                    now
            ));
            log.info("Seeded dev ERP suppliers SUP-EG-001 and SUP-EG-002.");
        }
    }
}