package com.sametkorkmaz.walletledger.users.api;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LoginResponseTest {
    @Test
    void toStringDoesNotIncludeAccessToken() {
        LoginResponse loginResponse = new LoginResponse("JWT");
        assertThat(loginResponse.toString()).doesNotContain("JWT");
    }
}
