package com.sametkorkmaz.walletledger.users.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Getter
public enum UsersErrorCode {
    INVALID_EMAIL("USERS-422-001", "Email is invalid"),
    INVALID_CREDENTIALS("USERS-401-001", "Invalid credentials"),
    EMAIL_ALREADY_REGISTERED("USERS-409-001", "Email is already registered"),
    INVALID_PASSWORD("USERS-422-002", "Password is invalid");

    private final String code;
    private final String title;
}
