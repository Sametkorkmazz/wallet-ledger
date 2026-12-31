package com.sametkorkmaz.walletledger.users.config;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class JwtPropertiesTest {
    @Test
    void toStringDoesNotIncludeSecret() {
        JwtProperties jwtProperties = new JwtProperties("SECRET", Duration.ofMinutes(15));
        assertThat(jwtProperties.toString()).doesNotContain("SECRET")
                .contains("ttl");
    }
}
