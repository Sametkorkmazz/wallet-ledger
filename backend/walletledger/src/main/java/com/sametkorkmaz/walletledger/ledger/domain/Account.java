package com.sametkorkmaz.walletledger.ledger.domain;

import com.sametkorkmaz.walletledger.shared.domain.UserId;

public record Account(AccountId id, UserId userId, Currency currency) {
    public boolean isUserAccount() {
        return userId != null;
    }
}
