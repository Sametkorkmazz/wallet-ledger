package com.sametkorkmaz.walletledger.users.domain;

public class InvalidPasswordException extends UsersRuleException {
    public InvalidPasswordException(String message) {
        super(message, UsersErrorCode.INVALID_PASSWORD);
    }
}
