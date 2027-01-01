package com.sametkorkmaz.walletledger.users.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record SignUpRequest(
        @NotBlank(message = "email must not be blank")
        @Schema(description = "Email address. Trimmed and stored in lower case", example = "ann@example.com")
        String email,
        @NotBlank(message = "password must not be blank")
        @Schema(description = "At least 10 characters, at most 72 UTF-8 bytes", example = "correct-horse-battery")
        String password) {

    @Override
    public String toString() {
        return "SignUpRequest{}";
    }
}
