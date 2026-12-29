package com.sametkorkmaz.walletledger.users.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Getter
public enum UsersErrorCode {
    INVALID_EMAIL("USERS-422-001", "Email is invalid"),
    EMAIL_ALREADY_REGISTERED("USERS-409-001", "Email is already registered");

    private final String code;
    private final String title;
}
