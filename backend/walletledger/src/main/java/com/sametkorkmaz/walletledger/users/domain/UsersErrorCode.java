package com.sametkorkmaz.walletledger.users.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Getter
public enum UsersErrorCode {
    INVALID_EMAIL("USERS-422-001", "Email is invalid");

    private final String code;
    private final String title;
}
