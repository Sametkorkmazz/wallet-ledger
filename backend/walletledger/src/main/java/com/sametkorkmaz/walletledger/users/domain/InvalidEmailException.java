package com.sametkorkmaz.walletledger.users.domain;

public class InvalidEmailException extends UsersRuleException {
    public InvalidEmailException() {
        super("Email format is invalid", UsersErrorCode.INVALID_EMAIL);
    }
}
