package com.sametkorkmaz.walletledger.users.api;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SignUpRequestTest {
    @Test
    void toStringDoesNotIncludePersonalData() {
        SignUpRequest signUpRequest = new SignUpRequest("ann@x.com", "test123456");
        assertThat(signUpRequest.toString()).doesNotContain("ann@x.com", "test123456");
    }
}
