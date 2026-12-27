package com.sametkorkmaz.walletledger.ledger.persistence;

import com.sametkorkmaz.walletledger.TestcontainersConfiguration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Import({TestcontainersConfiguration.class, IdempotencyStore.class})
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class IdempotencyStoreTest {

    @Autowired
    IdempotencyStore idempotencyStore;
    @Autowired
    JdbcTemplate jdbcTemplate;

    private void insertKey(UUID userId, Instant createdAt) {
        jdbcTemplate.update("INSERT INTO idempotency_keys (user_id, idempotency_key, request_hash, created_at) VALUES (?,?,?,?)",
                userId, UUID.randomUUID(), "a".repeat(64), createdAt.atOffset(ZoneOffset.UTC));
    }

    private int countKeys() {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM idempotency_keys", Integer.class);
    }

    @Nested
    @DisplayName("Delete older than")
    class DeleteOlderThan {
        @Test
        void deletesOnlyKeysOlderThanCutoff() {
            Instant cutoff = Instant.now();
            UUID userId = TestData.insertUser(jdbcTemplate);
            insertKey(userId, cutoff.minus(1, ChronoUnit.HOURS));
            insertKey(userId, cutoff.minus(1, ChronoUnit.HOURS));
            insertKey(userId, cutoff.plus(1, ChronoUnit.HOURS));
            int deleted = idempotencyStore.deleteOlderThan(cutoff, 10);
            assertThat(deleted).isEqualTo(2);
            assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM idempotency_keys WHERE created_at > ?", Integer.class, cutoff.atOffset(ZoneOffset.UTC)))
                    .isEqualTo(1);
        }

        @Test
        void deletesAtMostLimitRows() {
            Instant cutoff = Instant.now();
            UUID userId = TestData.insertUser(jdbcTemplate);
            for (int i = 0; i < 3; i++) {
                insertKey(userId, cutoff.minus(1, ChronoUnit.HOURS));
            }
            int deleted = idempotencyStore.deleteOlderThan(cutoff, 2);
            assertThat(deleted).isEqualTo(2);
            assertThat(countKeys()).isEqualTo(1);
        }
    }
}
