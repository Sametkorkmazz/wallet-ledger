package com.sametkorkmaz.walletledger;

import com.sametkorkmaz.walletledger.ledger.persistence.IdempotencyKeyCleanupProperties;
import com.sametkorkmaz.walletledger.users.config.JwtProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties({IdempotencyKeyCleanupProperties.class, JwtProperties.class})
public class WalletledgerApplication {

    public static void main(String[] args) {
        SpringApplication.run(WalletledgerApplication.class, args);
    }

}
