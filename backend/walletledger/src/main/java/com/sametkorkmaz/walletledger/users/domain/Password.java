package com.sametkorkmaz.walletledger.users.domain;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

public record Password(String value) {

    public Password {
        Objects.requireNonNull(value, "value must not be null");
        if (value.length() < 10) {
            throw new InvalidPasswordException("Password must be at least 10 characters");
        }
        if (value.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new InvalidPasswordException("Password is too long");
        }

    }

    @Override
    public String toString() {
        return "Password{}";
    }
}
