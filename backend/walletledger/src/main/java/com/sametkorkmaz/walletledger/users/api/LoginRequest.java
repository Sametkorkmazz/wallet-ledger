package com.sametkorkmaz.walletledger.users.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "email must not be blank")
        @Schema(description = "Email address used at sign-up. Upper and lower case do not matter",
                example = "ann@example.com")
        String email,
        @NotBlank(message = "password must not be blank")
        @Schema(description = "Password chosen at sign-up", example = "correct-horse-battery")
        String password) {

    @Override
    public String toString() {
        return "LoginRequest{}";
    }
}
