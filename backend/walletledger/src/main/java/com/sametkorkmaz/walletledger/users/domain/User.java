package com.sametkorkmaz.walletledger.users.domain;


import com.sametkorkmaz.walletledger.shared.domain.UserId;

import java.util.Objects;

public record User(UserId id, EmailAddress email, String passwordHash) {

    public User {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(email, "email must not be null");
        Objects.requireNonNull(passwordHash, "passwordHash must not be null");
    }

    @Override
    public String toString() {
        return "User{" +
                "id=" + id +
                '}';
    }
}
