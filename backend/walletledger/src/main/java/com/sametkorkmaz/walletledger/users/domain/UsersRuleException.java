package com.sametkorkmaz.walletledger.users.domain;

import lombok.Getter;

@Getter
public class UsersRuleException extends RuntimeException {
    private final UsersErrorCode errorCode;

    public UsersRuleException(String message, UsersErrorCode errorCode) {
        super(message);
        this.errorCode = errorCode;
    }
}
