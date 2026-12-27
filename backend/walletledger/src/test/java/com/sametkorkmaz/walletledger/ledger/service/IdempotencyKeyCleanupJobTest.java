package com.sametkorkmaz.walletledger.ledger.service;

import com.sametkorkmaz.walletledger.TestcontainersConfiguration;
import com.sametkorkmaz.walletledger.ledger.persistence.TestData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = {
        "wallet.idempotency.cleanup.batch-size=2",
        "wallet.idempotency.cleanup.retention=1h",
        "wallet.idempotency.cleanup.interval=1h"
})
class IdempotencyKeyCleanupJobTest {
    @Autowired
    IdempotencyKeyCleanupJob idempotencyKeyCleanupJob;
    @Autowired
    JdbcTemplate jdbcTemplate;

    @BeforeEach
    public void cleanTables() {
        TestData.cleanTables(jdbcTemplate);
    }

    private void insertKey(UUID userId, Instant createdAt) {
        jdbcTemplate.update("INSERT INTO idempotency_keys (user_id, idempotency_key, request_hash, created_at) VALUES (?,?,?,?)",
                userId, UUID.randomUUID(), "a".repeat(64), createdAt.atOffset(ZoneOffset.UTC));
    }

    @Nested
    @DisplayName("Delete older keys")
    class DeleteOlderKeys {
        @Test
        void deletesAllExpiredKeysAcrossBatches() {
            Instant now = Instant.now();
            UUID userId = TestData.insertUser(jdbcTemplate);
            for (int i = 0; i < 5; i++) {
                insertKey(userId, now.minus(2, ChronoUnit.HOURS));
            }
            insertKey(userId, now.minus(30, ChronoUnit.MINUTES));
            idempotencyKeyCleanupJob.deleteOlderKeys();
            assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM idempotency_keys", Integer.class)).isEqualTo(1);
            assertThat(jdbcTemplate.queryForObject("SELECT count(*) from idempotency_keys where created_at > ?", Integer.class,
                    now.minus(1, ChronoUnit.HOURS).atOffset(ZoneOffset.UTC))).isEqualTo(1);
        }
    }
}
