package com.sametkorkmaz.walletledger.ledger.persistence;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@ConfigurationProperties(value = "wallet.idempotency.cleanup")
@Validated
public record IdempotencyKeyCleanupProperties(
        @NotNull Duration interval,
        @NotNull Duration retention,
        @Positive int batchSize) {
}
