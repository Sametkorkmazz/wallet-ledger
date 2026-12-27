package com.sametkorkmaz.walletledger;

import com.sametkorkmaz.walletledger.ledger.persistence.IdempotencyKeyCleanupProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(IdempotencyKeyCleanupProperties.class)
public class WalletledgerApplication {

    public static void main(String[] args) {
        SpringApplication.run(WalletledgerApplication.class, args);
    }

}
