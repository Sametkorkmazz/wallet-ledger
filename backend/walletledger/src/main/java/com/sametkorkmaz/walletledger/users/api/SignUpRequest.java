package com.sametkorkmaz.walletledger.users.api;

import jakarta.validation.constraints.NotBlank;

public record SignUpRequest(
        @NotBlank(message = "email must not be blank")
        String email,
        @NotBlank(message = "password must not be blank")
        String password) {

    @Override
    public String toString() {
        return "SignUpRequest{}";
    }
}
