package com.sametkorkmaz.walletledger.users.domain;

import lombok.Getter;

@Getter
public class InvalidEmailException extends RuntimeException {
    private final UsersErrorCode errorCode;

    public InvalidEmailException() {
        super("Email format is invalid");
        this.errorCode = UsersErrorCode.INVALID_EMAIL;
    }
}
