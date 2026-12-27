package com.sametkorkmaz.walletledger.ledger.persistence;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.validation.autoconfigure.ValidationAutoConfiguration;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class IdempotencyKeyCleanupPropertiesTest {
    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ValidationAutoConfiguration.class))
            .withUserConfiguration(Config.class);

    @Test
    void rejectsZeroBatchSize() {
        runner.withPropertyValues(
                        "wallet.idempotency.cleanup.interval=10m",
                        "wallet.idempotency.cleanup.retention=24h",
                        "wallet.idempotency.cleanup.batch-size=0")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void bindsValidValues() {
        runner.withPropertyValues(
                        "wallet.idempotency.cleanup.interval=10m",
                        "wallet.idempotency.cleanup.retention=24h",
                        "wallet.idempotency.cleanup.batch-size=1000")
                .run(context -> assertThat(context.getBean(IdempotencyKeyCleanupProperties.class).retention())
                        .isEqualTo(Duration.ofHours(24)));
    }

    @EnableConfigurationProperties(IdempotencyKeyCleanupProperties.class)
    static class Config {
    }
}
