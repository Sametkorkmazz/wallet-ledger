package com.sametkorkmaz.walletledger.ledger.service;

import com.sametkorkmaz.walletledger.ledger.persistence.IdempotencyKeyCleanupProperties;
import com.sametkorkmaz.walletledger.ledger.persistence.IdempotencyStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;

@Component
@RequiredArgsConstructor
@Slf4j
public class IdempotencyKeyCleanupJob {
    private final IdempotencyKeyCleanupProperties idempotencyKeyCleanupProperties;
    private final IdempotencyStore idempotencyStore;
    private final TransactionTemplate transactionTemplate;

    @Scheduled(fixedDelayString = "${wallet.idempotency.cleanup.interval}", initialDelayString = "${wallet.idempotency.cleanup.interval}")
    public void deleteOlderKeys() {
        int limit = idempotencyKeyCleanupProperties.batchSize();
        Instant cutoff = Instant.now().minus(idempotencyKeyCleanupProperties.retention());
        int total = 0;
        int deleted;
        do {
            deleted = transactionTemplate.execute((status) -> idempotencyStore.deleteOlderThan(cutoff, limit));
            total += deleted;
        } while (deleted == limit);
        if (total > 0) {
            log.info("Deleted {} expired idempotency keys", total);
        }
    }
}
