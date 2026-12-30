package com.sametkorkmaz.walletledger.users.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

class PasswordConfigTest {
    private final PasswordEncoder passwordEncoder = new PasswordConfig().passwordEncoder();

    @Test
    void hashesPassword() {
        String originalPassword = "test123";
        String hashed = passwordEncoder.encode(originalPassword);
        assertThat(hashed).startsWith("{bcrypt}");
        assertThat(passwordEncoder.matches(originalPassword, hashed)).isTrue();
        assertThat(passwordEncoder.matches("test321", hashed)).isFalse();
    }
}
