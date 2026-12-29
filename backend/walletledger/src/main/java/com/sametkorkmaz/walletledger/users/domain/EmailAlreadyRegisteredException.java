package com.sametkorkmaz.walletledger.users.domain;

import lombok.Getter;

@Getter
public class EmailAlreadyRegisteredException extends RuntimeException {
    private final UsersErrorCode errorCode;

    public EmailAlreadyRegisteredException() {
        super("Email is already used");
        this.errorCode = UsersErrorCode.EMAIL_ALREADY_REGISTERED;
    }
}
