package com.sametkorkmaz.walletledger.users.api;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LoginRequestTest {
    @Test
    void toStringDoesNotIncludePersonalData() {
        LoginRequest loginRequest = new LoginRequest("ann@x.com", "test123456");
        assertThat(loginRequest.toString()).doesNotContain("ann@x.com", "test123456");
    }
}
