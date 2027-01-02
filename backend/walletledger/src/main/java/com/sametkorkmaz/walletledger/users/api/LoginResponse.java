package com.sametkorkmaz.walletledger.users.api;

import io.swagger.v3.oas.annotations.media.Schema;

public record LoginResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "JWT access token. Send it as a Bearer token in the Authorization header")
        String accessToken) {

    @Override
    public String toString() {
        return "LoginResponse{}";
    }
}
