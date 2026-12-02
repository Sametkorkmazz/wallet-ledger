package com.sametkorkmaz.walletledger.ledger.domain;

public record Account(AccountId id, UserId userId, Currency currency) {
    public boolean isUserAccount() {
        return userId != null;
    }
}
