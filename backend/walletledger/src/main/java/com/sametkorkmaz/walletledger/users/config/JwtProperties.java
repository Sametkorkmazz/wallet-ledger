package com.sametkorkmaz.walletledger.users.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@ConfigurationProperties(value = "wallet.jwt")
@Validated
public record JwtProperties(
        @NotBlank(message = "secret must not be blank") String secret,
        @NotNull(message = "ttl must not be null") Duration ttl
) {
    @Override
    public String toString() {
        return "JwtProperties{" +
                "ttl=" + ttl +
                '}';
    }
}
