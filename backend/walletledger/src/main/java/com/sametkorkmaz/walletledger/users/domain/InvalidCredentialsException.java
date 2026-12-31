package com.sametkorkmaz.walletledger.users.domain;

import lombok.Getter;

@Getter
public class InvalidCredentialsException extends RuntimeException {
    private final UsersErrorCode errorCode;

    public InvalidCredentialsException() {
        super("Invalid credentials");
        this.errorCode = UsersErrorCode.INVALID_CREDENTIALS;
    }
}
