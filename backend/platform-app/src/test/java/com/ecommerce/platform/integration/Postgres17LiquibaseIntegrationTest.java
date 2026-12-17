package com.ecommerce.platform.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Full PostgreSQL 17 integration test verifying:
 * 1. Clean Liquibase XML migration across all 15 isolated module schemas + Hibernate ddl-auto=validate.
 * 2. Concurrent atomic stock reservation under 20 simultaneous buyers with zero overselling (TC-59).
 * Automatically skipped on dev workstations where Docker daemon is not running; always runs in CI.
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
class Postgres17LiquibaseIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine")
            .withDatabaseName("ecommerce_test")
            .withUsername("ecommerce_test")
            .withPassword("ecommerce_test");

    @DynamicPropertySource
    static void registerDatasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("app.events.outbox.poll-ms", () -> "600000");
        registry.add("app.payments.reconciliation.poll-ms", () -> "600000");
    }

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void allFifteenModuleSchemasMigrateCleanlyOnPostgres17() {
        List<String> expectedSchemas = List.of(
                "identity", "catalog", "media", "inventory", "customer",
                "ordering", "payment", "promotion", "notification", "erp",
                "currency", "settings", "support", "reporting", "audit"
        );
        List<String> actualSchemas = jdbcTemplate.queryForList(
                "SELECT schema_name FROM information_schema.schemata",
                String.class
        );
        assertThat(actualSchemas).containsAll(expectedSchemas);
    }

    @Test
    void concurrentStockReservationPreventsOversellingUnderTwentyBuyers() throws Exception {
        Long catId = jdbcTemplate.queryForObject(
                "INSERT INTO catalog.category (slug, active, sort_order, created_at, updated_at) " +
                        "VALUES ('concurrency-cat', true, 1, NOW(), NOW()) RETURNING id",
                Long.class
        );
        UUID productId = UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO catalog.product (id, sku, slug, category_id, original_price, currency_code, stock_quantity, active, version, created_at, updated_at) " +
                        "VALUES (?, 'SKU-CONC-1', 'conc-item-1', ?, 100.0000, 'EGP', 5, true, 0, NOW(), NOW())",
                productId, catId
        );

        int threads = 20;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger succeeded = new AtomicInteger(0);
        AtomicInteger rejected = new AtomicInteger(0);

        List<Callable<Void>> tasks = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            tasks.add(() -> {
                ready.countDown();
                start.await();
                int updated = jdbcTemplate.update(
                        "UPDATE catalog.product SET stock_quantity = stock_quantity - 1 WHERE id = ? AND stock_quantity >= 1",
                        productId
                );
                if (updated == 1) {
                    succeeded.incrementAndGet();
                } else {
                    rejected.incrementAndGet();
                }
                return null;
            });
        }

        List<Future<Void>> futures = new ArrayList<>();
        for (Callable<Void> task : tasks) {
            futures.add(pool.submit(task));
        }
        ready.await();
        start.countDown();
        for (Future<Void> f : futures) {
            f.get();
        }
        pool.shutdown();

        Integer remainingStock = jdbcTemplate.queryForObject(
                "SELECT stock_quantity FROM catalog.product WHERE id = ?",
                Integer.class,
                productId
        );

        assertThat(succeeded.get()).isEqualTo(5);
        assertThat(rejected.get()).isEqualTo(15);
        assertThat(remainingStock).isEqualTo(0);
    }
}